package com.nursingexam.mcq.data

import android.content.Context
import com.nursingexam.mcq.model.ExamCategory
import com.nursingexam.mcq.model.Question
import org.json.JSONArray

object QuestionRepository {

    val gulfTestCategories: List<ExamCategory> = (1..12).map { testNumber ->
        ExamCategory(
            id = "GULF_TEST_$testNumber",
            title = "Prometric / DHA / HAAD / SNLE / DOH / MOH — Test $testNumber",
            subtitle = "150 Unique MCQs • No Negative Marking • Set $testNumber of 11",
            durationMinutes = 150,
            marksPerCorrect = 1.0,
            negativeMarks = 0.0
        )
    }

    val gulf100TestCategories: List<ExamCategory> = (1..20).map { testNumber ->
        val label = when {
            testNumber <= 4 -> "DHA 3 Prometric — Test $testNumber (100 Questions)"
            testNumber <= 6 -> "Prometric / NCLEX / Cases — Test $testNumber (100 Questions)"
            testNumber == 7 -> "Pediatrics / OBG / Management — Test 7 (100 Questions)"
            testNumber == 8 -> "Management / Prometric Mixed — Test 8 (100 Questions)"
            testNumber <= 10 -> "Prometric New Bank — Test $testNumber (100 Questions)"
            testNumber == 11 -> "Prometric New Bank & Mixed — Test 11 (100 Questions)"
            testNumber <= 14 -> "Prometric Recall Bank — Test $testNumber (100 Questions)"
            testNumber <= 16 -> "Prometric July Bank — Test $testNumber (100 Questions)"
            testNumber == 17 -> "Prometric July Bank & Mixed — Test 17 (100 Questions)"
            testNumber == 18 -> "Prometric Activities Bank & Mixed — Test 18 (100 Questions)"
            else -> "Prometric Activities Bank — Test $testNumber (100 Questions)"
        }
        ExamCategory(
            id = "GULF_100_TEST_$testNumber",
            title = label,
            subtitle = "100 Unique MCQs • No Negative Marking • Set $testNumber of 20",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.0
        )
    }

    val gulf50TestCategories: List<ExamCategory> = (1..29).map { testNumber ->
        val label = if (testNumber <= 8) {
            "Prometric Activities Bank — Test $testNumber (50 Questions)"
        } else {
            "Prometric / Nursing Bank — Test $testNumber (50 Questions)"
        }
        ExamCategory(
            id = "GULF_50_TEST_$testNumber",
            title = label,
            subtitle = "50 Unique MCQs • No Negative Marking • Set $testNumber of 29",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.0
        )
    }

    val nclexCategories = listOf(
        ExamCategory(
            id = "NCLEX_1",
            title = "NCLEX — Test 1 (Foundations of Nursing)",
            subtitle = "100 MCQs • With Rationales • No Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.0
        )
    )

    val msnMockCategories = listOf(
        ExamCategory(
            id = "MSN_ABG_MOCK_1",
            title = "ABG Sampling & Interpretation (AIIMS NORCET & PGIMER)",
            subtitle = "60 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_AKI_MOCK_1",
            title = "Acute Kidney Injury (AKI) (AIIMS NORCET & PGIMER)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_ADDISON_MOCK_1",
            title = "Addison's Disease (AIIMS NORCET & PGIMER)",
            subtitle = "54 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 54,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_BLOOD_DONATION_MOCK_1",
            title = "Blood Donation (AIIMS NORCET & PGIMER)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_BLOOD_SUGAR_MOCK_1",
            title = "Blood Sugar Assessment (AIIMS NORCET & PGIMER)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_BLOOD_TRANSFUSION_MOCK_1",
            title = "Blood Transfusion (AIIMS NORCET & PGIMER)",
            subtitle = "51 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 51,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_BOWEL_OBSTRUCTION_MOCK_1",
            title = "Bowel Obstruction (AIIMS NORCET & PGIMER)",
            subtitle = "60 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_ASTHMA_MOCK_1",
            title = "Bronchial Asthma & Status Asthmaticus (AIIMS NORCET & PGIMER)",
            subtitle = "30 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 30,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_CHF_MOCK_1",
            title = "Cardiac Heart Failure (AIIMS NORCET & PGIMER)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_CKD_MOCK_1",
            title = "Chronic Kidney Disease (CKD) (AIIMS NORCET & PGIMER)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_CHD_MOCK_1",
            title = "Congenital Heart Disease (AIIMS NORCET & PGIMER)",
            subtitle = "54 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 54,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_COPD_MOCK_1",
            title = "COPD (AIIMS NORCET & PGIMER)",
            subtitle = "60 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_CYSTIC_FIBROSIS_MOCK_1",
            title = "Cystic Fibrosis (AIIMS NORCET & PGIMER)",
            subtitle = "11 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 11,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_DIABETES_INSIPIDUS_MOCK_1",
            title = "Diabetes Insipidus (AIIMS NORCET & PGIMER)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_DIABETES_MELLITUS_MOCK_1",
            title = "Diabetes Mellitus (AIIMS NORCET & PGIMER)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_HYPOGLYCEMIA_MOCK_1",
            title = "Hypoglycemia (AIIMS NORCET & PGIMER)",
            subtitle = "38 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 38,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_SIADH_MOCK_1",
            title = "SIADH (AIIMS NORCET & PGIMER)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_CALCIUM_IMBALANCE_MOCK_1",
            title = "Calcium Imbalances (Hypocalcemia & Hypercalcemia)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_DKA_MOCK_1",
            title = "Diabetic Ketoacidosis (DKA) (AIIMS NORCET & PGIMER)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_DIC_MOCK_1",
            title = "Disseminated Intravascular Coagulation (DIC)",
            subtitle = "60 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_FLUID_ELECTROLYTE_MOCK_1",
            title = "Fluid & Electrolyte Imbalance (AIIMS NORCET & PGIMER)",
            subtitle = "60 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_FRACTURES_ORTHO_MOCK_1",
            title = "Fractures & Orthopedic Nursing (AIIMS NORCET & PGIMER)",
            subtitle = "60 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_HEMODIALYSIS_MOCK_1",
            title = "Hemodialysis (AIIMS NORCET & PGIMER)",
            subtitle = "60 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_HEMORRHOIDS_MOCK_1",
            title = "Hemorrhoids (AIIMS NORCET & PGIMER)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_HYPERKALEMIA_MOCK_1",
            title = "Hyperkalemia (AIIMS NORCET & PGIMER)",
            subtitle = "60 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_HHS_MOCK_1",
            title = "Hyperosmolar Coma (HHS) (AIIMS NORCET & PGIMER)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_HYPERTHYROIDISM_MOCK_1",
            title = "Hyperthyroidism & Graves Disease (AIIMS NORCET & PGIMER)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_HYPOTHYROIDISM_MOCK_1",
            title = "Hypothyroidism & Myxedema Coma (AIIMS NORCET & PGIMER)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_MAGNESIUM_IMBALANCE_MOCK_1",
            title = "Magnesium Imbalances (Hypo & Hypermagnesemia)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_POTASSIUM_IMBALANCE_MOCK_1",
            title = "Potassium Imbalances (Hyperkalemia & Hypokalemia)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_INFECTIVE_ENDOCARDITIS_MOCK_1",
            title = "Infective Endocarditis",
            subtitle = "60 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_KIDNEY_STONES_MOCK_1",
            title = "Kidney Stones (Nephrolithiasis)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_LIPOMA_MOCK_1",
            title = "Lipoma",
            subtitle = "54 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 54,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_LIVER_CIRRHOSIS_MOCK_1",
            title = "Liver Cirrhosis",
            subtitle = "54 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 54,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_MENINGITIS_MOCK_1",
            title = "Meningitis",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_MULTIPLE_SCLEROSIS_MOCK_1",
            title = "Multiple Sclerosis",
            subtitle = "44 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 44,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_MYOCARDIAL_INFARCTION_MOCK_1",
            title = "Myocardial Infarction (MI)",
            subtitle = "54 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 54,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_LIVER_BIOPSY_MOCK_1",
            title = "Liver Biopsy",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_URINE_OUTPUT_MOCK_1",
            title = "Urine Output Assessment",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_BLOOD_COAGULATION_MOCK_1",
            title = "Blood Cells & Coagulation Profile (BT, CT, Hb, RBC, PT, INR, aPTT)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_PANCREATIC_ENZYMES_MOCK_1",
            title = "Pancreatic Enzymes & Pancreatitis",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_THERAPEUTIC_DRUG_LEVELS_MOCK_1",
            title = "Therapeutic Drug Levels (TDM)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_PERNICIOUS_ANEMIA_MOCK_1",
            title = "Pernicious Anemia",
            subtitle = "60 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_PLEURAL_EFFUSION_MOCK_1",
            title = "Pleural Effusion & Thoracentesis",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_PNEUMONIA_MOCK_1",
            title = "Pneumonia (CAP, HAP, VAP & Aspiration)",
            subtitle = "40 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 40,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_PNEUMOTHORAX_ICD_MOCK_1",
            title = "Pneumothorax & Chest Tube Drainage (ICD)",
            subtitle = "40 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 40,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_PULSE_DEFICIT_MOCK_1",
            title = "Pulse Deficit",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_WATER_HAMMER_PULSE_MOCK_1",
            title = "Water-Hammer Pulse (Corrigan’s Pulse)",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_PULSUS_PARADOXUS_MOCK_1",
            title = "Pulsus Paradoxus",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_PULSUS_ALTERNANS_MOCK_1",
            title = "Pulsus Alternans",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_RENAL_FAILURE_MOCK_1",
            title = "Renal Failure (AKI & CKD)",
            subtitle = "60 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_RESPIRATORY_FAILURE_MOCK_1",
            title = "Respiratory Failure & Types",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_SEIZURES_EPILEPSY_MOCK_1",
            title = "Seizures & Epilepsy",
            subtitle = "50 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_TUBERCULOSIS_MOCK_1",
            title = "Tuberculosis (TB)",
            subtitle = "54 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 54,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "MSN_UTI_MOCK_1",
            title = "Urinary Tract Infection (UTI)",
            subtitle = "60 MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        )
    )

    val childHealthNursingPediatricsMockCategories = listOf(
        ExamCategory(
            id = "chn_croup_acute_epiglottitis",
            title = "Croup & Acute Epiglottitis",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_foreign_body_aspiration",
            title = "Foreign Body Aspiration",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_iv_cannula_pediatrics",
            title = "IV Cannula (Pediatric Nursing)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_asthma",
            title = "Pediatric Asthma",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_bronchiolitis",
            title = "Pediatric Bronchiolitis",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_acute_malnutrition",
            title = "Acute Malnutrition in Children",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_anthropometric_measurement",
            title = "Anthropometric Measurement",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_asthma_in_children",
            title = "Asthma in Children",
            subtitle = "Child Health Nursing (Pediatrics) • 25 MCQs",
            durationMinutes = 25,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_breastfeeding_lactation",
            title = "Breastfeeding & Lactation",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_acute_viral_bronchiolitis",
            title = "Acute Viral Bronchiolitis",
            subtitle = "Child Health Nursing (Pediatrics) • 25 MCQs",
            durationMinutes = 25,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_diarrhea_in_children",
            title = "Diarrhea in Children",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_diarrheal_disease_in_children",
            title = "Diarrheal Disease in Children",
            subtitle = "Child Health Nursing (Pediatrics) • 25 MCQs",
            durationMinutes = 25,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_acute_epiglottitis",
            title = "Acute Epiglottitis",
            subtitle = "Child Health Nursing (Pediatrics) • 25 MCQs",
            durationMinutes = 25,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_growth_and_development_monitoring",
            title = "Growth and Development Monitoring",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_growth_development_preventive_pediatrics",
            title = "Growth, Development & Preventive Pediatrics",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_hypothermia_newborns_children",
            title = "Hypothermia in Newborns & Children",
            subtitle = "Child Health Nursing (Pediatrics) • 14 MCQs",
            durationMinutes = 15,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_kangaroo_mother_care",
            title = "Kangaroo Mother Care (KMC)",
            subtitle = "Child Health Nursing (Pediatrics) • 25 MCQs",
            durationMinutes = 25,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_oral_leukoplakia",
            title = "Oral Leukoplakia",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_measles_rubeola",
            title = "Measles (Rubeola)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_muac_for_malnutrition",
            title = "MUAC for Malnutrition",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_neonatal_nursing_high_risk_newborn",
            title = "Neonatal Nursing & High-Risk Newborn Care",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_neonatology_high_risk_newborn",
            title = "Neonatology & High-Risk Newborn Care",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_oral_rehydration_therapy",
            title = "Oral Rehydration Therapy (ORT)",
            subtitle = "Child Health Nursing (Pediatrics) • 25 MCQs",
            durationMinutes = 25,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_cardiovascular_disorders_1",
            title = "Pediatric Cardiovascular Disorders (Set 1)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_cardiovascular_disorders_2",
            title = "Pediatric Cardiovascular Disorders (Set 2)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_congenital_heart_disease",
            title = "Pediatric Congenital Heart Disease",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_gi_gu_disorders",
            title = "Pediatric GI & Genitourinary Disorders",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_endocrine_metabolic_1",
            title = "Pediatric Endocrine & Metabolic Disorders (Set 1)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_dev_nutrition_immunization_neonatal",
            title = "Pediatric Growth, Nutrition, Immunization & Neonatal",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_fluid_electrolyte_mgmt",
            title = "Pediatric Fluid & Electrolyte Management",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_fluid_electrolyte_nutrition",
            title = "Pediatric Fluid, Electrolyte & Nutritional Disorders",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_endocrine_metabolic_2",
            title = "Pediatric Endocrine & Metabolic Disorders (Set 2)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_gi_hepatic_disorders",
            title = "Pediatric GI & Hepatic Disorders",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_endocrine_infectious_emergency",
            title = "Pediatric Endocrine, Infectious & Emergency Care",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_growth_dev_nutrition_immunization",
            title = "Pediatric Growth, Development, Nutrition & Immunization",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_meningitis_seizures_1",
            title = "Pediatric Meningitis & Seizures (Set 1)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_immunization_communicable",
            title = "Pediatric Immunization & Communicable Diseases",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_hematology_oncology_1",
            title = "Pediatric Hematology & Oncology (Set 1)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_neurologic_msk_1",
            title = "Pediatric Neurologic & Musculoskeletal (Set 1)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_neurologic_seizure",
            title = "Pediatric Neurologic & Seizure Disorders",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_msk_neuromuscular",
            title = "Pediatric Musculoskeletal & Neuromuscular",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_hematology_oncology_2",
            title = "Pediatric Hematology & Oncology (Set 2)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_hematology_oncology_3",
            title = "Pediatric Hematology & Oncology (Set 3)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_heme_onco_endo_infectious",
            title = "Pediatric Hematology, Oncology, Endocrine & Infectious",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_pneumonia_1",
            title = "Pediatric Pneumonia (Set 1)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_neurologic_msk_2",
            title = "Pediatric Neurological & Musculoskeletal (Set 2)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_renal_gu_1",
            title = "Pediatric Renal & Genitourinary (Set 1)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_vital_signs_assessment",
            title = "Pediatric Vital Signs Assessment",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_renal_gu_2",
            title = "Pediatric Renal & Genitourinary (Set 2)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pneumonia_in_children_2",
            title = "Pneumonia in Children (Set 2)",
            subtitle = "Child Health Nursing (Pediatrics) • 25 MCQs",
            durationMinutes = 25,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_tetralogy_of_fallot",
            title = "Tetralogy of Fallot (TOF)",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_respiratory_cardiovascular",
            title = "Pediatric Respiratory & Cardiovascular",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_meningitis_seizures_2",
            title = "Pediatric Meningitis & Seizures (Set 2)",
            subtitle = "Child Health Nursing (Pediatrics) • 12 MCQs",
            durationMinutes = 12,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_respiratory_airway",
            title = "Pediatric Respiratory & Airway Disorders",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "chn_pediatric_respiratory_disorders",
            title = "Pediatric Respiratory Disorders",
            subtitle = "Child Health Nursing (Pediatrics) • 50 MCQs",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        )
    )

    private val norcetMsnSetCounts = listOf(82, 81, 76, 80, 79, 85, 86, 83)

    val norcetMsnMockCategories: List<ExamCategory> = norcetMsnSetCounts.mapIndexed { idx, count ->
        val setNum = idx + 1
        ExamCategory(
            id = "NORCET_MSN_MOCK_SET_$setNum",
            title = "MSN Mock Test Set $setNum ($count Questions)",
            subtitle = "$count MCQs • Medical-Surgical Nursing • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        )
    }

    private val norcetNfSetCounts = listOf(50, 50, 50, 50)

    val norcetNursingFoundationCategories: List<ExamCategory> = norcetNfSetCounts.mapIndexed { idx, count ->
        val setNum = idx + 1
        ExamCategory(
            id = "NORCET_NF_MOCK_SET_$setNum",
            title = "Nursing Foundation Set $setNum ($count Questions)",
            subtitle = "$count MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = count,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        )
    }

    private val norcetPsySetCounts = listOf(35, 39, 42, 36, 42, 42, 19)

    val norcetPsychiatricCategories: List<ExamCategory> = norcetPsySetCounts.mapIndexed { idx, count ->
        val setNum = idx + 1
        ExamCategory(
            id = "NORCET_PSY_MOCK_SET_$setNum",
            title = "Psychiatric Set $setNum ($count Questions)",
            subtitle = "$count MCQs • Psychiatric Nursing • 1/3 Negative Marking",
            durationMinutes = count,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        )
    }

    val psychiatricNorcetScenarioCategories: List<ExamCategory> = (1..7).map { setNum ->
        val count = if (setNum < 7) 50 else 25
        ExamCategory(
            id = "PSY_NORCET_SCENARIO_SET_$setNum",
            title = "NORCET Scenario Set $setNum ($count Questions)",
            subtitle = "$count MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = count,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        )
    }

    val psychiatricMhnMockCategories = listOf(
        ExamCategory(
            id = "PSY_ADHD_MOCK_1",
            title = "ADHD",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_ALCOHOL_WITHDRAWAL_MOCK_1",
            title = "Alcohol Withdrawal",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_ALOGIA_MOCK_1",
            title = "Alogia",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_ANHEDONIA_MOCK_1",
            title = "Anhedonia",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_ANOREXIA_NERVOSA_MOCK_1",
            title = "Anorexia Nervosa",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_ANTIDEPRESSANTS_SSRI_SNRI_TCA_MOCK_1",
            title = "Anti Depression (SSRIs, SNRIs & TCAs)",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_ANTIDEPRESSANTS_MAOI_MOCK_1",
            title = "Antidepressants (MAOI)",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_ANTIPSYCHOTIC_DRUGS_MOCK_1",
            title = "Antipsychotic Drugs",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_ANXIETY_DISORDER_MOCK_1",
            title = "Anxiety Disorder",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_AVOLITION_MOCK_1",
            title = "Avolition",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_BINGE_EATING_MOCK_1",
            title = "Binge Eating",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_BIPOLAR_DISORDERS_MOCK_1",
            title = "Bipolar Disorders",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_CATATONIA_MOCK_1",
            title = "Catatonia",
            subtitle = "10 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 10,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_COGNITIVE_DEVELOPMENT_MOCK_1",
            title = "Cognitive Development",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_COGNITIVE_IMPAIRMENT_MOCK_1",
            title = "Cognitive Impairment",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_COMMUNITY_MHN_MOCK_1",
            title = "Community Mental Health Nursing",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_DEFENSE_MECHANISMS_MOCK_1",
            title = "Defense Mechanisms",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_DELIRIUM_MOCK_1",
            title = "Delirium",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_DELUSION_MOCK_1",
            title = "Delusion",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_DEPRESSION_MOCK_1",
            title = "Depression",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_DISABLED_CARE_MOCK_1",
            title = "Care of Persons with Disabilities",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_ECT_MOCK_1",
            title = "ECT (Electroconvulsive Therapy)",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_ELATION_MOCK_1",
            title = "Elation",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_HYPOCHONDRIASIS_MOCK_1",
            title = "Hypochondriasis",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_IMPORTANT_TERMINOLOGY_MOCK_1",
            title = "Important Terminology",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_LITHIUM_MOCK_1",
            title = "Lithium",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_MANIA_MOCK_1",
            title = "Mania",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_MSE_MOCK_1",
            title = "MSE (Mental State Examination)",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_OCD_MOCK_1",
            title = "OCD (Obsessive-Compulsive Disorder)",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_ODD_CD_SAD_MOCK_1",
            title = "ODD, Conduct Disorder & Social Anxiety",
            subtitle = "15 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 15,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_PERSONALITY_MOCK_1",
            title = "Personality",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_PERSONALITY_DISORDERS_MOCK_1",
            title = "Personality Disorders",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_PHOBIA_MOCK_1",
            title = "Phobia",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_POSITIVE_REINFORCEMENT_MOCK_1",
            title = "Positive Reinforcement Techniques",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_PTSD_MOCK_1",
            title = "Post-Traumatic Stress Syndrome (PTSD)",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_PSYCHOSEXUAL_THEORY_MOCK_1",
            title = "Psychosexual Theory",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_PSYCHOSOCIAL_STAGES_MOCK_1",
            title = "Psychosocial Stages of Development",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_SCHIZOPHRENIA_MOCK_1",
            title = "Schizophrenia",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_SEXUAL_DISORDER_MOCK_1",
            title = "Sexual Disorder",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_SUICIDE_MOCK_1",
            title = "Suicide",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_TRICHOTILLOMANIA_MOCK_1",
            title = "Trichotillomania",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PSY_WERNICKE_KORSAKOFF_MOCK_1",
            title = "Wernicke's & Korsakoff in Alcoholic Patient",
            subtitle = "8 MCQs • Psychiatric (Mental Health Nursing) • 1/3 Negative Marking",
            durationMinutes = 8,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        )
    )

    val nursingFoundationMockCategories = listOf(
        ExamCategory(
            id = "NF_BASICS_OF_INFECTION_MOCK_1",
            title = "Basics of Infection",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_BMW_MOCK_1",
            title = "Biomedical Waste Management",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_CVP_LINES_MOCK_1",
            title = "Care of Patient with CVP Lines",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_GAIT_ANALYSIS_MOCK_1",
            title = "Gait Analysis & Ambulation",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_BLOOD_SAMPLING_MOCK_1",
            title = "Blood Sampling (Venipuncture & ABG)",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_CVP_DRESSING_MOCK_1",
            title = "Central Venous Line (CVP) Dressing",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_ETT_TT_CARE_MOCK_1",
            title = "Endotracheal Tube (ETT) & Tracheostomy Tube (TT) Care",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_CHEST_TUBE_MOCK_1",
            title = "Chest Tube & Thoracostomy Drainage",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_HAND_HYGIENE_MOCK_1",
            title = "Hand Hygiene",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_CRUTCH_WALKING_MOCK_1",
            title = "Crutch Walking",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_RESTRAINTS_SAFETY_MOCK_1",
            title = "Patient Restraints & Safety",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_NG_TUBE_MOCK_1",
            title = "Nasogastric (NG) Tube Care & Feeding",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_AGP_MOCK_1",
            title = "Aerosol Generating Procedure",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_PRECAUTIONS_MOCK_1",
            title = "Standard & Transmission-Based Precautions",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_PART_2_MOCK_1",
            title = "Nursing Foundations Part 2",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_INFECTION_HAND_HYGIENE_MOCK_1",
            title = "Basics of Infection & Hand Hygiene",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_ULCER_CPR_POSITIONS_BMI_MOCK_1",
            title = "Pressure Ulcer, Preventive Care, CPR, Positions, Exam, Rule of Nines, BMI & Terms",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_BMW_PRECAUTIONS_AGP_PPE_MOCK_1",
            title = "Biomedical Waste, Precautions, AGP & PPE",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_OXYGEN_THERAPY_MOCK_1",
            title = "Oxygen Therapy & Delivery Devices",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_OXYGEN_AIRWAY_IV_CATHETER_MOCK_1",
            title = "Oxygen, Blood Sampling, ETT/TT, Suctioning, Transfusion, IV & Catheter",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_PPE_MOCK_1",
            title = "Personal Protective Equipment",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_MOBILITY_TUBES_CVP_CHEST_MOCK_1",
            title = "Crutch Walking, Gait, Restraints, NG Tube, CVP & Chest Tube",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_PART_1_MOCK_1",
            title = "Nursing Foundations Part 1",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_CPR_ONE_LINERS_MOCK_1",
            title = "CPR One Liners & Resuscitation",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_SHOCKABLE_RHYTHMS_MOCK_1",
            title = "Shockable Rhythms & Defibrillation",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_THERAPEUTIC_POSITIONS_MOCK_1",
            title = "Therapeutic & Clinical Positions",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_PHYSICAL_EXAM_TECHNIQUE_MOCK_1",
            title = "Physical Examination Technique",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_RULE_OF_NINES_MOCK_1",
            title = "Rule of Nines (Burn TBSA)",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_BMI_NUTRITIONAL_MOCK_1",
            title = "BMI Formula & Nutritional Assessment",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_CLEANING_THERMOMETERS_MOCK_1",
            title = "Cleaning Electronic Thermometers",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "NF_CLINICAL_TERMINOLOGY_MOCK_1",
            title = "Important Clinical Terminology",
            subtitle = "50 MCQs • Nursing Foundation • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        )
    )

    val communityHealthNursingMockCategories = listOf(
        ExamCategory(
            id = "CHN_INTRO_HEALTH_INDICATORS_MOCK_1",
            title = "Introduction to CHN & Health Indicators",
            subtitle = "50 MCQs • Community Health Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "CHN_ELEMENTS_PRINCIPLES_PHC_MOCK_1",
            title = "Elements & Principles of Primary Health Care (PHC)",
            subtitle = "50 MCQs • Community Health Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "CHN_HEALTH_SYSTEMS_COMMITTEES_MOCK_1",
            title = "Health Systems in India, Committees & Infrastructure",
            subtitle = "50 MCQs • Community Health Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "CHN_COMMUNICABLE_DISEASES_MOCK_1",
            title = "Communicable Diseases: Epidemiology & Control",
            subtitle = "50 MCQs • Community Health Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "CHN_NCDS_SCREENING_CONTROL_MOCK_1",
            title = "Noncommunicable Diseases (NCDs): Screening & Control",
            subtitle = "50 MCQs • Community Health Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "CHN_NATIONAL_HEALTH_PROGRAMS_MOCK_1",
            title = "National Health Programs & International Agencies",
            subtitle = "50 MCQs • Community Health Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "CHN_VACCINATION_COLD_CHAIN_MOCK_1",
            title = "Vaccination, National Immunization Schedule & Cold Chain",
            subtitle = "50 MCQs • Community Health Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "CHN_DEMOGRAPHY_VITAL_STATS_MOCK_1",
            title = "Demography, Vital Statistics & Population Dynamics",
            subtitle = "50 MCQs • Community Health Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "CHN_FAMILY_PLANNING_INDIA_MOCK_1",
            title = "Family Planning in India & MTP Act",
            subtitle = "50 MCQs • Community Health Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "CHN_ENVIRONMENTAL_HEALTH_BMW_MOCK_1",
            title = "Environmental Health, Sanitation & BMW Management",
            subtitle = "50 MCQs • Community Health Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "CHN_NUTRITION_PUBLIC_HEALTH_MOCK_1",
            title = "Nutrition in Public Health, Malnutrition & Food Safety",
            subtitle = "50 MCQs • Community Health Nursing • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        )
    )

    val pharmacologyMockCategories = listOf(
        ExamCategory(
            id = "PHARM_INTRO_MOCK_1",
            title = "Introduction to Pharmacology",
            subtitle = "52 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 52,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_CNS_MOCK_1",
            title = "Central Nervous System Pharmacology",
            subtitle = "52 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 52,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_EMERGENCY_DRUGS_MOCK_1",
            title = "Emergency & Resuscitation Drugs",
            subtitle = "52 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 52,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_ANESTHETICS_MOCK_1",
            title = "General & Local Anesthetics",
            subtitle = "52 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 52,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_CVS_MOCK_1",
            title = "Cardiovascular System Pharmacology",
            subtitle = "50 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_RESPIRATORY_MOCK_1",
            title = "Respiratory System Pharmacology",
            subtitle = "50 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_ANTIMANIC_ANTIPSYCHOTIC_MOCK_1",
            title = "Antimanic & Antipsychotic Drugs",
            subtitle = "50 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_ANTIDEPRESSANTS_MOCK_1",
            title = "Antidepressant Pharmacology",
            subtitle = "50 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_SEDATIVES_HYPNOTICS_MOCK_1",
            title = "Sedatives & Hypnotics Pharmacology",
            subtitle = "50 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_OPIOIDS_MOCK_1",
            title = "Opioid Analgesics & Antagonists",
            subtitle = "50 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_ENDOCRINOLOGY_MOCK_1",
            title = "Endocrinology Pharmacology",
            subtitle = "50 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_ANTIMICROBIALS_MOCK_1",
            title = "Antimicrobial Pharmacology",
            subtitle = "50 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_NSAIDS_MOCK_1",
            title = "Non-Steroidal Anti-Inflammatory Drugs (NSAIDs)",
            subtitle = "50 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_ANTITUMOR_STEROIDS_MOCK_1",
            title = "Antitumor Drugs & Corticosteroids",
            subtitle = "50 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_ANTICOAGULANTS_ANTIHISTAMINES_MOCK_1",
            title = "Anticoagulants & Antihistamines",
            subtitle = "50 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_GI_MOCK_1",
            title = "Gastrointestinal System Pharmacology",
            subtitle = "50 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_ANTIEPILEPTICS_MOCK_1",
            title = "Antiepileptic Drugs (Anticonvulsants)",
            subtitle = "50 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_RENAL_DIURETICS_MOCK_1",
            title = "Renal System & Diuretic Pharmacology",
            subtitle = "50 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PHARM_TOXICOLOGY_ANTIDOTES_MOCK_1",
            title = "Clinical Toxicology & Specific Antidotes",
            subtitle = "50 MCQs • Pharmacology • 1/3 Negative Marking",
            durationMinutes = 50,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
    )

    val nursingManagementLeadershipMockCategories = listOf(
        ExamCategory("subject_nml_hospital_admin_stats", "Hospital Admin Structure & Statistics", "55 MCQs • Nursing Management • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_nml_in_service_education", "In-Service Education", "55 MCQs • Nursing Management • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_nml_management_process", "Management Process", "55 MCQs • Nursing Management • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_nml_nursing_services", "Management of Nursing Services", "55 MCQs • Nursing Management • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_nml_modern_management_theories", "Modern Management Theories", "55 MCQs • Nursing Management • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_nml_org_behavior", "Organizational Behavior & Human Relations", "55 MCQs • Nursing Management • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_nml_principles", "Principles of Management", "55 MCQs • Nursing Management • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_nml_leadership", "Transformational & Transactional Leadership", "55 MCQs • Nursing Management • 1/3 Negative Marking", 55, 1.0, 0.33)
    )

    val forensicNursingIndianLawsMockCategories = listOf(
        ExamCategory("subject_forensic_antidotes", "Antidotes", "50 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_forensic_asphyxial_death", "Asphyxial Death", "50 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_forensic_bichats_mode_of_death", "Bichat's Mode of Death", "52 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 52, 1.0, 0.33),
        ExamCategory("subject_forensic_blast_injury", "Blast Injury", "50 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_forensic_death", "Death", "52 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 52, 1.0, 0.33),
        ExamCategory("subject_forensic_definitions", "Definitions", "52 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 52, 1.0, 0.33),
        ExamCategory("subject_forensic_drug_abuse", "Drug Abuse", "50 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_forensic_embalming", "Embalming", "52 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 52, 1.0, 0.33),
        ExamCategory("subject_forensic_toxicology", "Forensic Toxicology", "52 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 52, 1.0, 0.33),
        ExamCategory("subject_forensic_traumatology", "Forensic Traumatology", "50 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_forensic_maintenance_of_medical_record", "Maintenance of Medical Record", "52 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 52, 1.0, 0.33),
        ExamCategory("subject_forensic_phobias", "Phobias", "50 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_forensic_pocso_act", "POCSO Act", "50 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_forensic_poisoning", "Poisoning", "52 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 52, 1.0, 0.33),
        ExamCategory("subject_forensic_postmortem_changes", "Postmortem Changes", "52 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 52, 1.0, 0.33),
        ExamCategory("subject_forensic_postmortem_techniques", "Postmortem Techniques & Methods", "52 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 52, 1.0, 0.33),
        ExamCategory("subject_forensic_important_terminology", "Important Terminology", "50 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_forensic_skull_fracture", "Skull Fracture", "50 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_forensic_snake_bite", "Snake Bite", "50 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_forensic_tattoo", "Tattoo", "52 MCQs • Forensic Nursing & Indian Laws • 1/3 Negative Marking", 52, 1.0, 0.33)
    )

    val nursingEducationMockCategories = listOf(
        ExamCategory("subject_nedu_communication", "Communication", "55 MCQs • Nursing Education • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_nedu_curriculum", "Curriculum", "55 MCQs • Nursing Education • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_nedu_emotional_intelligence", "Emotional Intelligence", "55 MCQs • Nursing Education • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_nedu_evidence_based_teaching", "Evidence-Based Teaching", "55 MCQs • Nursing Education • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_nedu_interpersonal_relationship", "Interpersonal Relationship", "55 MCQs • Nursing Education • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_nedu_domains_of_taxonomy", "Domains of Taxonomy", "50 MCQs • Nursing Education • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_nedu_intro_nursing_education", "Introduction to Nursing Education", "49 MCQs • Nursing Education • 1/3 Negative Marking", 49, 1.0, 0.33),
        ExamCategory("subject_nedu_philosophy_in_education", "Philosophy in Education", "45 MCQs • Nursing Education • 1/3 Negative Marking", 45, 1.0, 0.33),
        ExamCategory("subject_nedu_teaching_learning_process", "Teaching-Learning Process", "49 MCQs • Nursing Education • 1/3 Negative Marking", 49, 1.0, 0.33),
        ExamCategory("subject_nedu_ot_nursing", "Operating Theatre (OT) Nursing", "50 MCQs • Nursing Education • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_nedu_pgi_domains_of_taxonomy", "PGI: Domains of Taxonomy", "30 MCQs • Nursing Education • 1/3 Negative Marking", 30, 1.0, 0.33),
        ExamCategory("subject_nedu_pgi_intro_nursing_education", "PGI: Intro to Nursing Education", "32 MCQs • Nursing Education • 1/3 Negative Marking", 32, 1.0, 0.33),
        ExamCategory("subject_nedu_pgi_philosophy_in_education", "PGI: Philosophy in Education", "30 MCQs • Nursing Education • 1/3 Negative Marking", 30, 1.0, 0.33),
        ExamCategory("subject_nedu_pgi_symposium_av_aids", "PGI: Symposium, Panel & AV Aids", "28 MCQs • Nursing Education • 1/3 Negative Marking", 28, 1.0, 0.33),
        ExamCategory("subject_nedu_pgi_teaching_learning_process", "PGI: Teaching-Learning Process", "11 MCQs • Nursing Education • 1/3 Negative Marking", 11, 1.0, 0.33)
    )

    val obgTestMockCategories = listOf(
        ExamCategory("subject_obg_bishop_score", "Bishop Score & Cervical Ripening", "50 MCQs • OBG Test • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_obg_contraceptives", "Contraception & Family Planning", "55 MCQs • OBG Test • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_obg_hormones", "Hormones in Pregnancy", "50 MCQs • OBG Test • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_obg_infertility", "Infertility & Assisted Reproduction", "50 MCQs • OBG Test • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_obg_puerperium", "Puerperium & Postnatal Care", "55 MCQs • OBG Test • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_obg_gynecological_disorders", "Disorders in Gynecology", "55 MCQs • OBG Test • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_obg_high_yield_pearls", "OBG High-Yield One-Liners & Pearls", "50 MCQs • OBG Test • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_obg_menstrual_cycle", "Menstrual Cycle, Menopause & Fertilization", "50 MCQs • OBG Test • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_obg_infections_prolapse", "Reproductive Infections & Pelvic Prolapse", "50 MCQs • OBG Test • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_obg_labor_partogram_pph", "Labor, Partogram & Postpartum Hemorrhage", "60 MCQs • OBG Test • 1/3 Negative Marking", 60, 1.0, 0.33),
        ExamCategory("subject_obg_fetus_pregnancy_basics", "Fetus & Basics of Pregnancy", "55 MCQs • OBG Test • 1/3 Negative Marking", 55, 1.0, 0.33),
        ExamCategory("subject_obg_bleeding_hypertension", "Bleeding & Hypertension in Pregnancy", "60 MCQs • OBG Test • 1/3 Negative Marking", 60, 1.0, 0.33),
        ExamCategory("subject_obg_anemia_rh_negative", "Anemia & Rh-Negative Pregnancy", "55 MCQs • OBG Test • 1/3 Negative Marking", 55, 1.0, 0.33)
    )

    val nursingResearchStatisticsMockCategories = listOf(
        ExamCategory("subject_nr_basics", "Nursing Research Basics", "50 MCQs • Nursing Research & Statistics • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_nr_literature_review", "Literature Review", "49 MCQs • Nursing Research & Statistics • 1/3 Negative Marking", 49, 1.0, 0.33),
        ExamCategory("subject_nr_hypothesis_assumptions", "Hypothesis & Assumptions", "43 MCQs • Nursing Research & Statistics • 1/3 Negative Marking", 43, 1.0, 0.33),
        ExamCategory("subject_nr_approaches_designs", "Research Approaches & Designs", "50 MCQs • Nursing Research & Statistics • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_nr_sample_sampling", "Sample & Sampling Techniques", "50 MCQs • Nursing Research & Statistics • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_nr_data_collection", "Tools & Methods of Data Collection", "50 MCQs • Nursing Research & Statistics • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_nr_pilot_study", "Pilot Study", "50 MCQs • Nursing Research & Statistics • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_nr_analysis_of_data", "Analysis of Data", "50 MCQs • Nursing Research & Statistics • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_nr_statistics", "Statistics", "50 MCQs • Nursing Research & Statistics • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_nr_normal_distribution", "Normal Distribution & NPC", "48 MCQs • Nursing Research & Statistics • 1/3 Negative Marking", 48, 1.0, 0.33),
        ExamCategory("subject_nr_analysis_interpretations", "Data Analysis & Interpretations", "50 MCQs • Nursing Research & Statistics • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_nr_communication_findings", "Communication of Research Findings", "50 MCQs • Nursing Research & Statistics • 1/3 Negative Marking", 50, 1.0, 0.33)
    )

    val targetNorcetPrelimsCategories = (listOf(1, 2, 3, 5, 6, 7, 8, 9, 10, 11) + (12..25).toList()).mapIndexed { index, setNum ->
        ExamCategory(
            "TARGET_NORCET_SET_$setNum",
            "NORCET Mock Test – Set ${index + 1}",
            "100 MCQs • AIIMS NORCET Prelims • 1/3 Negative Marking",
            90,
            1.0,
            0.33
        )
    }


    val microbiologyMockCategories = listOf(
        ExamCategory("subject_micro_basics", "Topic 1: Basics of Microbiology", "50 MCQs • Microbiology • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_micro_immune_system", "Topic 2: The Immune System", "50 MCQs • Microbiology • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_micro_disinfection_sterilization", "Topic 3: Disinfection & Sterilization", "50 MCQs • Microbiology • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_micro_general_bacteriology", "Topic 4: General Bacteriology", "50 MCQs • Microbiology • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_micro_gram_pos_neg", "Topic 5: Gram-Positive vs. Gram-Negative", "50 MCQs • Microbiology • 1/3 Negative Marking", 50, 1.0, 0.33)
    )

    val biochemistryAndNutritionMockCategories = listOf(
        ExamCategory("subject_biochem_amino_acids", "Amino Acids", "50 MCQs • Biochemistry & Nutrition • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_biochem_body_minerals", "Body Minerals", "50 MCQs • Biochemistry & Nutrition • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_biochem_fats_lipids", "Fats (Lipids)", "50 MCQs • Biochemistry & Nutrition • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_biochem_immunochemistry", "Immunochemistry", "50 MCQs • Biochemistry & Nutrition • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_biochem_therapeutic_diets", "Therapeutic Diets", "50 MCQs • Biochemistry & Nutrition • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_biochem_isoenzymes", "Isoenzymes & Plasma Enzymes", "50 MCQs • Biochemistry & Nutrition • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_biochem_miscellaneous", "Miscellaneous Topics", "50 MCQs • Biochemistry & Nutrition • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_biochem_organ_function_tests", "Organ Function Tests", "50 MCQs • Biochemistry & Nutrition • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_biochem_blood_collection_tubes", "Blood Collection Tubes", "50 MCQs • Biochemistry & Nutrition • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_biochem_carbs_proteins", "Carbohydrates & Proteins", "50 MCQs • Biochemistry & Nutrition • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_biochem_cell_structure", "Cell Structure & Functions", "50 MCQs • Biochemistry & Nutrition • 1/3 Negative Marking", 50, 1.0, 0.33),
        ExamCategory("subject_biochem_vitamins", "Vitamins & their Diseases", "50 MCQs • Biochemistry & Nutrition • 1/3 Negative Marking", 50, 1.0, 0.33)
    )

    val anatomyAndPhysiologyMockCategories = listOf(
        ExamCategory(
            id = "ANAT_EMBRYOLOGY_MOCK_1",
            title = "Module 01: Human Embryology & Developmental Anatomy",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_CARTILAGE_MOCK_1",
            title = "Module 03: Cartilage Structure, Classification & Clinical Pathology",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_SKIN_MOCK_1",
            title = "Module 04: Anatomy & Physiology of the Skin",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_SURFACE_LANDMARKS_MOCK_1",
            title = "Module 05: Basics of Human Anatomy, Surface Landmarks & Fascial Spaces",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_CVS_MOCK_1",
            title = "Module 06: Cardiovascular System Anatomy & Physiology",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_RESPIRATORY_MOCK_1",
            title = "Module 07: Respiratory System Anatomy & Physiology",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_GI_MOCK_1",
            title = "Module 08: Gastrointestinal System Anatomy & Physiology",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_MUSCULOSKELETAL_MOCK_1",
            title = "Module 09: Musculoskeletal System Anatomy & Physiology",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_ENDOCRINE_MOCK_1",
            title = "Module 10: Endocrine System Anatomy & Physiology",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_MUSCULAR_MOCK_1",
            title = "Module 14: Muscular System & Neuromuscular Physiology",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_HISTOLOGY_MOCK_1",
            title = "Module 02: General Anatomy & Basic Histology",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_REPRODUCTIVE_EMBRYOLOGY_MOCK_1",
            title = "Module 11: Reproductive System & Embryology",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_NEURO_SENSES_MOCK_1",
            title = "Module 15: Nervous System, Neurophysiology & Special Senses",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_HORMONAL_REGULATION_MOCK_1",
            title = "Module 16: Endocrine System & Hormonal Regulation",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_BLOOD_HEMATOLOGY_MOCK_1",
            title = "Module 17: Cardiovascular System — Blood & Hematology",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_HEART_HEMODYNAMICS_MOCK_1",
            title = "Module 18: Cardiovascular System — Heart & Hemodynamics",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_GAS_EXCHANGE_MOCK_1",
            title = "Module 19: Respiratory System & Gas Exchange",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_GI_PHYSIOLOGY_MOCK_1",
            title = "Module 20: Digestive System & Gastrointestinal Physiology",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_RENAL_ACID_BASE_MOCK_1",
            title = "Module 21: Renal System, Fluid Balance & Acid-Base Physiology",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_REPRODUCTIVE_DEV_MOCK_1",
            title = "Module 22: Reproductive System & Developmental Physiology",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_INTEGUMENTARY_CELL_MOCK_1",
            title = "Module 12: Integumentary System, Cell & Tissue Physiology",
            subtitle = "100 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_SKELETAL_OSTEOLOGY_MOCK_1",
            title = "Module 13: Skeletal System, Osteology & Articulations",
            subtitle = "15 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 15,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ANAT_MUSCULAR_DRILL_MOCK_1",
            title = "Module 14 (Focused Drill): Muscular System & Neuromuscular Physiology",
            subtitle = "15 MCQs • Anatomy & Physiology • 1/3 Negative Marking",
            durationMinutes = 15,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        )
    )

    val pgiPyqCategories = listOf(
        ExamCategory(
            id = "PGI_CHD_2015",
            title = "PGIMER Chandigarh Staff Nurse (2015)",
            subtitle = "80 MCQs • 1/4 Negative Marking",
            durationMinutes = 80,
            marksPerCorrect = 1.0,
            negativeMarks = 0.25
        ),
        ExamCategory(
            id = "PGI_CHD_2016",
            title = "PGI Chandigarh Staff Nurse (2016)",
            subtitle = "69 MCQs • 1/4 Negative Marking",
            durationMinutes = 70,
            marksPerCorrect = 1.0,
            negativeMarks = 0.25
        ),
        ExamCategory(
            id = "PGIMS_ROHTAK_2017",
            title = "PGIMS Rohtak Staff Nurse (2017)",
            subtitle = "100 MCQs • 1/4 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.25
        ),
        ExamCategory(
            id = "PGI_CHD_2020",
            title = "PGIMER Chandigarh Nursing Officer (2020)",
            subtitle = "69 MCQs • 1/4 Negative Marking",
            durationMinutes = 70,
            marksPerCorrect = 1.0,
            negativeMarks = 0.25
        ),
        ExamCategory(
            id = "PGIMS_ROHTAK_2020",
            title = "PGIMS Rohtak Staff Nurse (2020)",
            subtitle = "90 MCQs • 1/4 Negative Marking",
            durationMinutes = 90,
            marksPerCorrect = 1.0,
            negativeMarks = 0.25
        ),
        ExamCategory(
            id = "PGI_SANGRUR_2023",
            title = "PGIMER Sangrur Nursing Officer (2023)",
            subtitle = "87 MCQs • 1/4 Negative Marking",
            durationMinutes = 90,
            marksPerCorrect = 1.0,
            negativeMarks = 0.25
        ),
        ExamCategory(
            id = "PGICH_NOIDA_2025",
            title = "PGICH Noida Nursing Officer (2025)",
            subtitle = "100 MCQs • 1/4 Negative Marking",
            durationMinutes = 100,
            marksPerCorrect = 1.0,
            negativeMarks = 0.25
        ),
        ExamCategory(
            id = "PGI_SANGRUR_2025",
            title = "PGIMER Sangrur Nursing Officer (2025)",
            subtitle = "73 MCQs • 1/4 Negative Marking",
            durationMinutes = 75,
            marksPerCorrect = 1.0,
            negativeMarks = 0.25
        )
    )

    val pgiChandigarhCategories: List<ExamCategory> = (1..6).map { setNumber ->
        val questionCount = if (setNumber < 6) 100 else 97
        ExamCategory(
            id = "PGI_CHD_SET_$setNumber",
            title = "PGI Chandigarh — Set $setNumber ($questionCount Questions)",
            subtitle = "$questionCount MCQs • PGIMER Nursing Officer • 1/4 Negative Marking",
            durationMinutes = questionCount,
            marksPerCorrect = 1.0,
            negativeMarks = 0.25
        )
    }

    val indianExamCategories = listOf(
        ExamCategory(
            id = "NORCET",
            title = "AIIMS NORCET",
            subtitle = "Nursing Officer Recruitment • 1/3 Negative Marking",
            durationMinutes = 90,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "PROMETRIC",
            title = "Prometric / Gulf Full Question Bank",
            subtitle = "All 1,100+ Gulf Licensure MCQs • No Negative Marking",
            durationMinutes = 150,
            marksPerCorrect = 1.0,
            negativeMarks = 0.0
        ),
        ExamCategory(
            id = "RRB_NS",
            title = "RRB Nursing Superintendent",
            subtitle = "Railway Recruitment Board • 1/3 Negative Marking",
            durationMinutes = 90,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "ALL_NO",
            title = "All Nursing Officer Mock",
            subtitle = "Combined High-Yield MCQs Across All Exams",
            durationMinutes = 60,
            marksPerCorrect = 1.0,
            negativeMarks = 0.25
        )
    )

    val rrbShiftCategories = listOf(
        ExamCategory(
            id = "RRB_SHIFT_1",
            title = "RRB Nursing Superintendent — Previous Year 2025 (1st Shift)",
            subtitle = "100 MCQs • 1/3 Negative Marking • 2025 Shift 1",
            durationMinutes = 90,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "RRB_SHIFT_2",
            title = "RRB Nursing Superintendent — Previous Year 2025 (2nd Shift)",
            subtitle = "100 MCQs • 1/3 Negative Marking • 2025 Shift 2",
            durationMinutes = 90,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "RRB_SHIFT_3",
            title = "RRB Nursing Superintendent — Previous Year 2025 (3rd Shift)",
            subtitle = "99 MCQs • 1/3 Negative Marking • 2025 Shift 3",
            durationMinutes = 90,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        )
    )

    val rrb2026ShiftCategories = listOf(
        ExamCategory(
            id = "RRB_2026_SHIFT_1",
            title = "RRB Nursing Superintendent — Previous Year 2026 (1st Shift)",
            subtitle = "100 MCQs • 1/3 Negative Marking • 2026 Shift 1",
            durationMinutes = 90,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "RRB_2026_SHIFT_2",
            title = "RRB Nursing Superintendent — Previous Year 2026 (2nd Shift)",
            subtitle = "100 MCQs • 1/3 Negative Marking • 2026 Shift 2",
            durationMinutes = 90,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        ),
        ExamCategory(
            id = "RRB_2026_SHIFT_3",
            title = "RRB Nursing Superintendent — Previous Year 2026 (3rd Shift)",
            subtitle = "100 MCQs • 1/3 Negative Marking • 2026 Shift 3",
            durationMinutes = 90,
            marksPerCorrect = 1.0,
            negativeMarks = 0.33
        )
    )

    val examCategories: List<ExamCategory> =
        gulfTestCategories + gulf100TestCategories + gulf50TestCategories + rrbShiftCategories + rrb2026ShiftCategories + pgiPyqCategories + norcetMsnMockCategories + norcetNursingFoundationCategories + norcetPsychiatricCategories + nclexCategories + msnMockCategories + indianExamCategories

    @Volatile
    private var cachedQuestions: List<Question>? = null

    private val builtInQuestions = listOf(
        Question(
            id = 1,
            examTags = listOf("NORCET", "SGPGI", "ALL_NO"),
            subject = "Medical-Surgical Nursing",
            text = "What is the normal serum potassium (K+) range in a healthy adult?",
            options = listOf("1.5 – 2.5 mEq/L", "3.5 – 5.0 mEq/L", "5.5 – 7.0 mEq/L", "135 – 145 mEq/L"),
            correctOptionIndex = 1
        ),
        Question(
            id = 2,
            examTags = listOf("PROMETRIC", "NORCET", "ALL_NO"),
            subject = "Fundamentals of Nursing",
            text = "Which intramuscular (IM) injection site is preferred for a 6-month-old infant?",
            options = listOf("Dorsogluteal", "Deltoid", "Vastus lateralis", "Ventrogluteal"),
            correctOptionIndex = 2
        ),
        Question(
            id = 3,
            examTags = listOf("RRB_NS", "JKSSB_NS", "ALL_NO"),
            subject = "OBG Nursing",
            text = "Which medication is the drug of choice for preventing and controlling seizures in severe preeclampsia and eclampsia?",
            options = listOf("Phenytoin", "Diazepam", "Magnesium sulfate", "Labetalol"),
            correctOptionIndex = 2
        ),
        Question(
            id = 4,
            examTags = listOf("SGPGI", "PROMETRIC", "ALL_NO"),
            subject = "Pharmacology",
            text = "What is the specific antidote for acetaminophen (paracetamol) overdose?",
            options = listOf("Naloxone", "Flumazenil", "N-acetylcysteine", "Protamine sulfate"),
            correctOptionIndex = 2
        ),
        Question(
            id = 5,
            examTags = listOf("PGI_CHD", "NORCET", "ALL_NO"),
            subject = "Medical-Surgical Nursing",
            text = "Which clinical finding is most characteristic of acute left-sided heart failure?",
            options = listOf("Jugular venous distension", "Dependent pitting edema", "Pulmonary crackles and dyspnea", "Hepatomegaly"),
            correctOptionIndex = 2
        ),
        Question(
            id = 6,
            examTags = listOf("PGI_SANGRUR", "RRB_NS", "ALL_NO"),
            subject = "Pediatric Nursing",
            text = "Which vaccine is administered intradermally at birth under India's Universal Immunization Programme (UIP)?",
            options = listOf("Hepatitis B", "OPV-0", "BCG", "Pentavalent"),
            correctOptionIndex = 2
        ),
        Question(
            id = 7,
            examTags = listOf("JKSSB_NS", "PGI_CHD", "ALL_NO"),
            subject = "Community Health Nursing",
            text = "Immunization against communicable diseases is an example of which level of prevention?",
            options = listOf("Primordial prevention", "Primary prevention", "Secondary prevention", "Tertiary prevention"),
            correctOptionIndex = 1
        ),
        Question(
            id = 8,
            examTags = listOf("NORCET", "PROMETRIC", "PGI_SANGRUR", "ALL_NO"),
            subject = "Fundamentals of Nursing",
            text = "What is the standard chest compression-to-ventilation ratio for single-rescuer adult CPR?",
            options = listOf("15:2", "30:2", "5:1", "15:1"),
            correctOptionIndex = 1
        )
    )

    /** Looks up questions by id, keeping the given order (used to restore a saved quiz). */
    fun getQuestionsByIds(context: Context, ids: List<Int>): List<Question> {
        val byId = loadFromAssetsOrFallback(context).associateBy { it.id }
        return ids.mapNotNull { byId[it] }
    }

    fun getQuestionsForExam(context: Context, examId: String): List<Question> {
        val allQuestions = loadFromAssetsOrFallback(context)
        if (examId == "ALL_NO") return allQuestions.shuffled()
        if (examId.startsWith("PGI_CHD_SET_")) {
            val setIndex = (examId.removePrefix("PGI_CHD_SET_").toIntOrNull() ?: 1) - 1
            val chunks = allQuestions
                .filter { "PGI_CHD" in it.examTags }
                .sortedBy { it.id }
                .chunked(100)
            return chunks.getOrElse(setIndex) { emptyList() }
        }
        val filtered = allQuestions.filter { examId in it.examTags }
        if (examId.startsWith("NCLEX_") || examId.startsWith("MSN_") || examId.startsWith("PED_")) return filtered
        // A test with no matching questions returns empty (the UI shows "Test unavailable")
        // instead of silently serving the whole 25k-question bank.
        return filtered.shuffled()
    }

    @Synchronized
    private fun loadFromAssetsOrFallback(context: Context): List<Question> {
        cachedQuestions?.let { return it }
        val loaded = try {
            val parsed = mutableListOf<Question>()
            val baseJson = context.assets.open("questions.json")
                .bufferedReader().use { it.readText() }
            parsed += parseJsonQuestions(baseJson)

            for (folderName in listOf(
                "prometric_tests",
                "prometric_100_questions",
                "prometric_50_questions",
                "rrb_ns_tests",
                "pgi_pyq_tests",
                "norcet_mock_test/msn_mock_test",
                "norcet_mock_test/nursing_foundation",
                "norcet_mock_test/psychiatric",
                "nclex_tests",
                "subject_wise_mock_test/msn_mock_test",
                "subject_wise_mock_test/child_health_nursing_pediatrics_mock_test",
                "subject_wise_mock_test/psychiatric_mhn_mock_test",
                "subject_wise_mock_test/psychiatric_mhn_mock_test/norcet_scenario_based_test",
                "subject_wise_mock_test/nursing_foundation_mock_test",
                "subject_wise_mock_test/community_health_nursing_mock_test",
                "subject_wise_mock_test/pharmacology_mock_test",
                "subject_wise_mock_test/anatomy_and_physiology_mock_test",
                "subject_wise_mock_test/biochemistry_and_nutrition_mock_test",
                "subject_wise_mock_test/microbiology_mock_test",
                "subject_wise_mock_test/nursing_education_mock_test",
                "subject_wise_mock_test/nursing_management_and_leadership_mock_test",
                "subject_wise_mock_test/forensic_nursing_and_indian_laws_mock_test",
                "subject_wise_mock_test/obg_test_mock_test",
                "subject_wise_mock_test/nursing_research_and_statistics_mock_test",
                "target_norcet_1_prelims_series"
            )) {
                val testFiles = context.assets.list(folderName)
                    ?.filter { it.endsWith(".json") }
                    ?.sorted()
                    .orEmpty()
                for (fileName in testFiles) {
                    try {
                        val jsonString = context.assets.open("$folderName/$fileName")
                            .bufferedReader().use { it.readText() }
                        parsed += parseJsonQuestions(jsonString, fileName.removeSuffix(".json"))
                    } catch (_: Exception) {
                        // One unreadable file must not discard the rest of the question bank.
                    }
                }
            }
            parsed.ifEmpty { builtInQuestions }
        } catch (_: Exception) {
            builtInQuestions
        }
        cachedQuestions = loaded
        return loaded
    }

    /**
     * Parses one question file. Tolerates the several schemas used by the bundled data
     * (`text` or `question`; `examTags`, `tags`, `examTag`, `examCategory` or `category`).
     * A malformed question is skipped instead of failing the whole file.
     * [fileTag] (the file's base name) is added as an extra tag so per-file tests still match.
     */
    internal fun parseJsonQuestions(jsonString: String, fileTag: String? = null): List<Question> {
        val array = JSONArray(jsonString)
        val out = ArrayList<Question>(array.length())
        for (i in 0 until array.length()) {
            val q = try {
                parseOneQuestion(array.getJSONObject(i), fileTag)
            } catch (_: Exception) {
                null
            }
            if (q != null) out += q
        }
        return out
    }

    private fun parseOneQuestion(obj: org.json.JSONObject, fileTag: String?): Question? {
        val text = obj.optString("text", "").ifBlank { obj.optString("question", "") }.trim()
        val optsJson = obj.optJSONArray("options") ?: return null
        val options = List(optsJson.length()) { optsJson.optString(it, "").trim() }
        val correct = obj.optInt("correctOptionIndex", -1)
        // Reject unusable questions: no text, fewer than 2 options, blank option, bad answer index.
        if (text.isEmpty() || options.size < 2 || options.any { it.isEmpty() }) return null
        if (correct !in options.indices) return null

        val tags = LinkedHashSet<String>()
        fun addArray(a: JSONArray?) { if (a != null) for (j in 0 until a.length()) a.optString(j, "").takeIf { it.isNotBlank() }?.let(tags::add) }
        addArray(obj.optJSONArray("examTags"))
        addArray(obj.optJSONArray("tags"))
        for (key in listOf("examTag", "examCategory", "category")) {
            obj.optString(key, "").takeIf { it.isNotBlank() }?.let(tags::add)
        }
        fileTag?.let(tags::add)

        val subject = obj.optString("subject", "").ifBlank { obj.optString("topic", "") }.ifBlank { "General" }
        return Question(
            id = obj.getInt("id"),
            examTags = tags.toList(),
            subject = subject,
            text = text,
            options = options,
            correctOptionIndex = correct,
            rationale = obj.optString("rationale", "")
        )
    }
}
