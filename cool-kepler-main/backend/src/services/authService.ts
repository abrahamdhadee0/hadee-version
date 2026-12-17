import crypto from 'node:crypto';
import { CacheClient } from '../cache/multiTierCache.js';

export interface AuthUserRecord {
  name: string;
  phone: string;
  email: string;
  passwordHash: string;
  createdAt: string;
}

export interface ActiveDeviceSession {
  phone: string;
  deviceId: string;
  sessionToken: string;
  createdAt: string;
}

export type AuthActionResult =
  | { ok: true; status: 200 | 201; user: Omit<AuthUserRecord, 'passwordHash'>; sessionToken: string }
  | { ok: false; status: 400 | 401 | 404 | 409; error: string };

const SESSION_TTL_MS = 30 * 24 * 60 * 60 * 1000; // 30 days
const OTP_TTL_MS = 5 * 60 * 1000; // 5 minutes
const USER_TTL_MS = 365 * 24 * 60 * 60 * 1000; // 1 year

/**
 * High-concurrency authentication service with strict single-device session locking.
 * An account can only hold one active deviceId session at a time; attempts from a
 * second device are rejected with 409 Conflict until the first device logs out.
 */
export class AuthService {
  private readonly usersByPhone = new Map<string, AuthUserRecord>();
  private readonly phoneByEmail = new Map<string, string>();
  private readonly activeSessions = new Map<string, ActiveDeviceSession>();
  private readonly pendingOtps = new Map<string, { otp: string; expiresAt: number }>();

  constructor(private readonly cache: CacheClient) {}

  private normalizePhone(phone: string): string {
    return phone.replace(/[^0-9+]/g, '');
  }

  private hashPassword(password: string): string {
    return crypto.createHash('sha256').update(password).digest('hex');
  }

  private async getUserByPhone(phone: string): Promise<AuthUserRecord | null> {
    const norm = this.normalizePhone(phone);
    const mem = this.usersByPhone.get(norm);
    if (mem) return mem;

    const cached = await this.cache.get(`auth:user:phone:${norm}`);
    if (cached) {
      const parsed = JSON.parse(cached) as AuthUserRecord;
      this.usersByPhone.set(norm, parsed);
      if (parsed.email) this.phoneByEmail.set(parsed.email.toLowerCase(), norm);
      return parsed;
    }
    return null;
  }

  private async findUser(identifier: string): Promise<AuthUserRecord | null> {
    const raw = identifier.trim();
    if (!raw) return null;

    if (raw.includes('@')) {
      const email = raw.toLowerCase();
      let phone = this.phoneByEmail.get(email);
      if (!phone) {
        phone = (await this.cache.get(`auth:email:${email}`)) ?? undefined;
      }
      if (!phone) return null;
      return this.getUserByPhone(phone);
    }

    return this.getUserByPhone(raw);
  }

  private async getActiveSession(phone: string): Promise<ActiveDeviceSession | null> {
    const norm = this.normalizePhone(phone);
    const cached = await this.cache.get(`auth:session:${norm}`);
    if (cached) {
      return JSON.parse(cached) as ActiveDeviceSession;
    }
    return this.activeSessions.get(norm) ?? null;
  }

  private async setActiveSession(session: ActiveDeviceSession): Promise<void> {
    const norm = this.normalizePhone(session.phone);
    this.activeSessions.set(norm, session);
    await this.cache.set(`auth:session:${norm}`, JSON.stringify(session), SESSION_TTL_MS);
  }

  private async clearActiveSession(phone: string): Promise<void> {
    const norm = this.normalizePhone(phone);
    this.activeSessions.delete(norm);
    await this.cache.del(`auth:session:${norm}`);
  }

  async register(input: {
    name: string;
    phone: string;
    email?: string;
    password: string;
    deviceId: string;
  }): Promise<AuthActionResult> {
    const name = input.name?.trim() || '';
    const phone = this.normalizePhone(input.phone || '');
    const email = (input.email || '').trim().toLowerCase();
    const password = input.password || '';
    const deviceId = input.deviceId?.trim() || '';

    if (!name) return { ok: false, status: 400, error: 'Name is required' };
    if (phone.length < 7) return { ok: false, status: 400, error: 'Valid phone number is required' };
    if (!deviceId) return { ok: false, status: 400, error: 'deviceId is required' };
    if (password.length < 4) {
      return { ok: false, status: 400, error: 'Password must be at least 4 characters' };
    }

    if (await this.getUserByPhone(phone)) {
      return { ok: false, status: 409, error: 'Phone number is already registered' };
    }
    if (email && (await this.findUser(email))) {
      return { ok: false, status: 409, error: 'Email is already registered' };
    }

    const user: AuthUserRecord = {
      name,
      phone,
      email,
      passwordHash: this.hashPassword(password),
      createdAt: new Date().toISOString(),
    };

    this.usersByPhone.set(phone, user);
    await this.cache.set(`auth:user:phone:${phone}`, JSON.stringify(user), USER_TTL_MS);
    if (email) {
      this.phoneByEmail.set(email, phone);
      await this.cache.set(`auth:email:${email}`, phone, USER_TTL_MS);
    }

    const sessionToken = crypto.randomUUID();
    const session: ActiveDeviceSession = {
      phone,
      deviceId,
      sessionToken,
      createdAt: new Date().toISOString(),
    };
    await this.cache.setIfAbsent(`auth:session:${phone}`, JSON.stringify(session), SESSION_TTL_MS);
    this.activeSessions.set(phone, session);

    const { passwordHash: _, ...publicUser } = user;
    return { ok: true, status: 201, user: publicUser, sessionToken };
  }

  private async issueSessionForDevice(
    user: AuthUserRecord,
    deviceId: string
  ): Promise<AuthActionResult> {
    if (!deviceId.trim()) {
      return { ok: false, status: 400, error: 'deviceId is required' };
    }

    const sessionKey = `auth:session:${this.normalizePhone(user.phone)}`;
    const existing = await this.getActiveSession(user.phone);
    if (existing && existing.deviceId !== deviceId) {
      return {
        ok: false,
        status: 409,
        error:
          'This account is already logged in on another device. Please log out from that device first.',
      };
    }

    const sessionToken = existing?.sessionToken || crypto.randomUUID();
    const newSession: ActiveDeviceSession = {
      phone: user.phone,
      deviceId,
      sessionToken,
      createdAt: existing?.createdAt || new Date().toISOString(),
    };

    if (!existing) {
      // Atomic NX lock prevents two devices racing at the exact same millisecond
      const acquired = await this.cache.setIfAbsent(
        sessionKey,
        JSON.stringify(newSession),
        SESSION_TTL_MS
      );
      if (!acquired) {
        const winner = await this.getActiveSession(user.phone);
        if (winner && winner.deviceId !== deviceId) {
          return {
            ok: false,
            status: 409,
            error:
              'This account is already logged in on another device. Please log out from that device first.',
          };
        }
      }
      this.activeSessions.set(this.normalizePhone(user.phone), newSession);
    } else {
      await this.setActiveSession(newSession);
    }

    const { passwordHash: _, ...publicUser } = user;
    return { ok: true, status: 200, user: publicUser, sessionToken };
  }

  async loginWithPassword(input: {
    identifier: string;
    password: string;
    deviceId: string;
  }): Promise<AuthActionResult> {
    const user = await this.findUser(input.identifier || '');
    if (!user) {
      return { ok: false, status: 404, error: 'Account not found. Please register first.' };
    }
    if (user.passwordHash !== this.hashPassword(input.password || '')) {
      return { ok: false, status: 401, error: 'Incorrect password' };
    }
    return this.issueSessionForDevice(user, input.deviceId || '');
  }

  async sendOtp(identifier: string): Promise<{ ok: boolean; status: number; message: string; devOtp?: string }> {
    const user = await this.findUser(identifier || '');
    if (!user) {
      return { ok: false, status: 404, message: 'Please register first before requesting an OTP' };
    }
    const otp = String(crypto.randomInt(100000, 999999));
    const expiresAt = Date.now() + OTP_TTL_MS;
    this.pendingOtps.set(user.phone, { otp, expiresAt });
    await this.cache.set(`auth:otp:${user.phone}`, otp, OTP_TTL_MS);

    return {
      ok: true,
      status: 200,
      message: `OTP sent to ${identifier.includes('@') ? user.email : user.phone} (Demo OTP: ${otp})`,
      devOtp: otp,
    };
  }

  async loginWithOtp(input: {
    identifier: string;
    otp: string;
    deviceId: string;
  }): Promise<AuthActionResult> {
    const user = await this.findUser(input.identifier || '');
    if (!user) {
      return { ok: false, status: 404, error: 'Account not found. Please register first.' };
    }

    const cachedOtp = await this.cache.get(`auth:otp:${user.phone}`);
    const localOtp = this.pendingOtps.get(user.phone);
    const validOtp =
      cachedOtp ?? (localOtp && localOtp.expiresAt > Date.now() ? localOtp.otp : null);

    if (!validOtp || validOtp !== (input.otp || '').trim()) {
      return { ok: false, status: 401, error: 'Invalid or expired OTP' };
    }

    this.pendingOtps.delete(user.phone);
    await this.cache.set(`auth:otp:${user.phone}`, '', 1);
    return this.issueSessionForDevice(user, input.deviceId || '');
  }

  async logout(input: { phone: string; deviceId: string }): Promise<{ ok: boolean }> {
    const norm = this.normalizePhone(input.phone || '');
    const existing = await this.getActiveSession(norm);
    if (existing && existing.deviceId === input.deviceId) {
      await this.clearActiveSession(norm);
    }
    return { ok: true };
  }

  async validateSession(input: { phone: string; deviceId: string; sessionToken: string }): Promise<boolean> {
    const existing = await this.getActiveSession(input.phone || '');
    if (!existing) return false;
    return existing.deviceId === input.deviceId && existing.sessionToken === input.sessionToken;
  }
}
