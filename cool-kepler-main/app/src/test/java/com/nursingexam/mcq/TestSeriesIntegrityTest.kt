package com.nursingexam.mcq

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TestSeriesIntegrityTest {

    private fun locateAssetsDir(): File {
        val candidates = listOf(
            File("src/main/assets"),
            File("app/src/main/assets")
        )
        return candidates.first { it.exists() }
    }

    private fun verifyFolder(
        assetsDir: File,
        folderName: String,
        testCount: Int,
        questionsPerTest: Int,
        filePattern: (Int) -> String,
        tagPattern: (Int) -> String,
        minOptionsForTest: (Int) -> Int = { 4 },
        seenIds: MutableSet<Int>,
        seenStems: MutableSet<String>
    ) {
        val folder = File(assetsDir, folderName)
        assertTrue("$folderName folder must exist", folder.isDirectory)

        for (t in 1..testCount) {
            val testFile = File(folder, filePattern(t))
            assertTrue("Missing ${testFile.name} in $folderName", testFile.exists())
            val array = JSONArray(testFile.readText())
            assertEquals("${testFile.name} must have exactly $questionsPerTest MCQs", questionsPerTest, array.length())

            val expectedTag = tagPattern(t)
            val minOpts = minOptionsForTest(t)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val id = obj.getInt("id")
                val text = obj.getString("text").trim()
                val options = obj.getJSONArray("options")
                val correctIdx = obj.getInt("correctOptionIndex")
                val tags = (0 until obj.getJSONArray("examTags").length())
                    .map { obj.getJSONArray("examTags").getString(it) }

                assertTrue("Rationale must be present for question $id", obj.optString("rationale", "").isNotBlank())
                assertTrue("Expected $expectedTag tag in question $id", expectedTag in tags)
                assertTrue(
                    "Question $id must have $minOpts..4 options (got ${options.length()})",
                    options.length() in minOpts..4
                )
                for (o in 0 until options.length()) {
                    assertTrue("Option empty for question $id", options.getString(o).isNotBlank())
                }
                assertTrue(
                    "Invalid correctOptionIndex $correctIdx for question $id (options=${options.length()})",
                    correctIdx in 0 until options.length()
                )
                assertTrue("Duplicate id $id across tests", seenIds.add(id))

                val normStem = text.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
                assertTrue("Duplicate stem in ${testFile.name}: $text", seenStems.add(normStem))
            }
        }
    }

    @Test
    fun bothPrometricTestSeriesFoldersAreUniqueAndValid() {
        val assetsDir = locateAssetsDir()
        val seenIds = mutableSetOf<Int>()
        val seenStems = mutableSetOf<String>()

        verifyFolder(
            assetsDir = assetsDir,
            folderName = "prometric_tests",
            testCount = 12,
            questionsPerTest = 150,
            filePattern = { "test_$it.json" },
            tagPattern = { "GULF_TEST_$it" },
            seenIds = seenIds,
            seenStems = seenStems,
            minOptionsForTest = { testNum -> if (testNum <= 7) 4 else 2 }
        )

        verifyFolder(
            assetsDir = assetsDir,
            folderName = "prometric_100_questions",
            testCount = 20,
            questionsPerTest = 100,
            filePattern = { "test_${it}_100_questions.json" },
            tagPattern = { "GULF_100_TEST_$it" },
            minOptionsForTest = { testNum -> if (testNum <= 11) 4 else 2 },
            seenIds = seenIds,
            seenStems = seenStems
        )
        assertEquals(
            "prometric_100_questions must contain exactly 20 tests",
            20,
            File(assetsDir, "prometric_100_questions").listFiles { f -> f.name.endsWith(".json") }?.size
        )

        verifyFolder(
            assetsDir = assetsDir,
            folderName = "prometric_50_questions",
            testCount = 29,
            questionsPerTest = 50,
            filePattern = { "test_${it}_50_questions.json" },
            tagPattern = { "GULF_50_TEST_$it" },
            minOptionsForTest = { 2 },
            seenIds = seenIds,
            seenStems = seenStems
        )
        assertEquals(
            "prometric_50_questions must contain exactly 29 tests",
            29,
            File(assetsDir, "prometric_50_questions").listFiles { f -> f.name.endsWith(".json") }?.size
        )

        val baseArray = JSONArray(File(assetsDir, "questions.json").readText())
        for (i in 0 until baseArray.length()) {
            val obj = baseArray.getJSONObject(i)
            val id = obj.getInt("id")
            val text = obj.getString("text").trim()
            val options = obj.getJSONArray("options")
            val correctIdx = obj.getInt("correctOptionIndex")
            assertTrue("Rationale must be present for question $id", obj.optString("rationale", "").isNotBlank())
            assertTrue("Question $id must have 2..4 options", options.length() in 2..4)
            assertTrue("Invalid correctOptionIndex in questions.json id=$id", correctIdx in 0 until options.length())
            assertTrue("Duplicate id $id in questions.json", seenIds.add(id))
            val normStem = text.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
            assertTrue("Duplicate stem in questions.json: $text", seenStems.add(normStem))
        }

        val msnTopics = listOf(
            Triple("abg_sampling_interpretation.json", 60, "MSN_ABG_MOCK_1"),
            Triple("acute_kidney_injury.json", 50, "MSN_AKI_MOCK_1"),
            Triple("addisons_disease.json", 54, "MSN_ADDISON_MOCK_1"),
            Triple("blood_donation.json", 50, "MSN_BLOOD_DONATION_MOCK_1"),
            Triple("blood_sugar_assessment.json", 50, "MSN_BLOOD_SUGAR_MOCK_1"),
            Triple("blood_transfusion.json", 51, "MSN_BLOOD_TRANSFUSION_MOCK_1"),
            Triple("bowel_obstruction.json", 60, "MSN_BOWEL_OBSTRUCTION_MOCK_1"),
            Triple("bronchial_asthma.json", 30, "MSN_ASTHMA_MOCK_1"),
            Triple("cardiac_heart_failure.json", 50, "MSN_CHF_MOCK_1"),
            Triple("chronic_kidney_disease.json", 50, "MSN_CKD_MOCK_1"),
            Triple("congenital_heart_disease.json", 54, "MSN_CHD_MOCK_1"),
            Triple("copd.json", 60, "MSN_COPD_MOCK_1"),
            Triple("cystic_fibrosis.json", 11, "MSN_CYSTIC_FIBROSIS_MOCK_1"),
            Triple("diabetes_insipidus.json", 50, "MSN_DIABETES_INSIPIDUS_MOCK_1"),
            Triple("diabetes_mellitus.json", 50, "MSN_DIABETES_MELLITUS_MOCK_1"),
            Triple("hypoglycemia.json", 38, "MSN_HYPOGLYCEMIA_MOCK_1"),
            Triple("siadh.json", 50, "MSN_SIADH_MOCK_1"),
            Triple("calcium_imbalances.json", 50, "MSN_CALCIUM_IMBALANCE_MOCK_1"),
            Triple("diabetic_ketoacidosis.json", 50, "MSN_DKA_MOCK_1"),
            Triple("disseminated_intravascular_coagulation.json", 60, "MSN_DIC_MOCK_1"),
            Triple("fluid_electrolyte_imbalance.json", 60, "MSN_FLUID_ELECTROLYTE_MOCK_1"),
            Triple("fractures_orthopedic_nursing.json", 60, "MSN_FRACTURES_ORTHO_MOCK_1"),
            Triple("hemodialysis.json", 60, "MSN_HEMODIALYSIS_MOCK_1"),
            Triple("hemorrhoids.json", 50, "MSN_HEMORRHOIDS_MOCK_1"),
            Triple("hyperkalemia.json", 60, "MSN_HYPERKALEMIA_MOCK_1"),
            Triple("hyperosmolar_hyperglycemic_state.json", 50, "MSN_HHS_MOCK_1"),
            Triple("hyperthyroidism.json", 50, "MSN_HYPERTHYROIDISM_MOCK_1"),
            Triple("hypothyroidism.json", 50, "MSN_HYPOTHYROIDISM_MOCK_1"),
            Triple("magnesium_imbalances.json", 50, "MSN_MAGNESIUM_IMBALANCE_MOCK_1"),
            Triple("potassium_imbalances.json", 50, "MSN_POTASSIUM_IMBALANCE_MOCK_1"),
            Triple("infective_endocarditis.json", 60, "MSN_INFECTIVE_ENDOCARDITIS_MOCK_1"),
            Triple("kidney_stones_nephrolithiasis.json", 50, "MSN_KIDNEY_STONES_MOCK_1"),
            Triple("lipoma.json", 54, "MSN_LIPOMA_MOCK_1"),
            Triple("liver_cirrhosis.json", 54, "MSN_LIVER_CIRRHOSIS_MOCK_1"),
            Triple("meningitis.json", 50, "MSN_MENINGITIS_MOCK_1"),
            Triple("multiple_sclerosis.json", 44, "MSN_MULTIPLE_SCLEROSIS_MOCK_1"),
            Triple("myocardial_infarction.json", 54, "MSN_MYOCARDIAL_INFARCTION_MOCK_1"),
            Triple("liver_biopsy.json", 50, "MSN_LIVER_BIOPSY_MOCK_1"),
            Triple("urine_output.json", 50, "MSN_URINE_OUTPUT_MOCK_1"),
            Triple("blood_coagulation_profile.json", 50, "MSN_BLOOD_COAGULATION_MOCK_1"),
            Triple("pancreatic_enzymes.json", 50, "MSN_PANCREATIC_ENZYMES_MOCK_1"),
            Triple("therapeutic_drug_levels.json", 50, "MSN_THERAPEUTIC_DRUG_LEVELS_MOCK_1"),
            Triple("pernicious_anemia.json", 60, "MSN_PERNICIOUS_ANEMIA_MOCK_1"),
            Triple("pleural_effusion_thoracentesis.json", 50, "MSN_PLEURAL_EFFUSION_MOCK_1"),
            Triple("pneumonia.json", 40, "MSN_PNEUMONIA_MOCK_1"),
            Triple("pneumothorax_chest_tube.json", 40, "MSN_PNEUMOTHORAX_ICD_MOCK_1"),
            Triple("pulse_deficit.json", 50, "MSN_PULSE_DEFICIT_MOCK_1"),
            Triple("water_hammer_pulse.json", 50, "MSN_WATER_HAMMER_PULSE_MOCK_1"),
            Triple("pulsus_paradoxus.json", 50, "MSN_PULSUS_PARADOXUS_MOCK_1"),
            Triple("pulsus_alternans.json", 50, "MSN_PULSUS_ALTERNANS_MOCK_1"),
            Triple("renal_failure_aki_ckd.json", 60, "MSN_RENAL_FAILURE_MOCK_1"),
            Triple("respiratory_failure.json", 50, "MSN_RESPIRATORY_FAILURE_MOCK_1"),
            Triple("seizures_epilepsy.json", 50, "MSN_SEIZURES_EPILEPSY_MOCK_1"),
            Triple("tuberculosis.json", 54, "MSN_TUBERCULOSIS_MOCK_1"),
            Triple("urinary_tract_infection.json", 60, "MSN_UTI_MOCK_1")
        )
        val msnDir = File(assetsDir, "subject_wise_mock_test/msn_mock_test")
        assertEquals(
            msnTopics.size,
            msnDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        for ((fileName, expectedCount, expectedTag) in msnTopics) {
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "subject_wise_mock_test/msn_mock_test",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { fileName },
                tagPattern = { expectedTag },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }

        val childHealthTopics = listOf(
            Triple("chn_croup_acute_epiglottitis.json", 50, "chn_croup_acute_epiglottitis"),
            Triple("chn_foreign_body_aspiration.json", 50, "chn_foreign_body_aspiration"),
            Triple("chn_iv_cannula_pediatrics.json", 50, "chn_iv_cannula_pediatrics"),
            Triple("chn_pediatric_asthma.json", 50, "chn_pediatric_asthma"),
            Triple("chn_pediatric_bronchiolitis.json", 50, "chn_pediatric_bronchiolitis"),
            Triple("chn_acute_malnutrition.json", 50, "chn_acute_malnutrition"),
            Triple("chn_anthropometric_measurement.json", 50, "chn_anthropometric_measurement"),
            Triple("chn_asthma_in_children.json", 25, "chn_asthma_in_children"),
            Triple("chn_breastfeeding_lactation.json", 50, "chn_breastfeeding_lactation"),
            Triple("chn_acute_viral_bronchiolitis.json", 25, "chn_acute_viral_bronchiolitis"),
            Triple("chn_diarrhea_in_children.json", 50, "chn_diarrhea_in_children"),
            Triple("chn_diarrheal_disease_in_children.json", 25, "chn_diarrheal_disease_in_children"),
            Triple("chn_acute_epiglottitis.json", 25, "chn_acute_epiglottitis"),
            Triple("chn_growth_and_development_monitoring.json", 50, "chn_growth_and_development_monitoring"),
            Triple("chn_growth_development_preventive_pediatrics.json", 50, "chn_growth_development_preventive_pediatrics"),
            Triple("chn_hypothermia_newborns_children.json", 14, "chn_hypothermia_newborns_children"),
            Triple("chn_kangaroo_mother_care.json", 25, "chn_kangaroo_mother_care"),
            Triple("chn_oral_leukoplakia.json", 50, "chn_oral_leukoplakia"),
            Triple("chn_measles_rubeola.json", 50, "chn_measles_rubeola"),
            Triple("chn_muac_for_malnutrition.json", 50, "chn_muac_for_malnutrition"),
            Triple("chn_neonatal_nursing_high_risk_newborn.json", 50, "chn_neonatal_nursing_high_risk_newborn"),
            Triple("chn_neonatology_high_risk_newborn.json", 50, "chn_neonatology_high_risk_newborn"),
            Triple("chn_oral_rehydration_therapy.json", 25, "chn_oral_rehydration_therapy"),
            Triple("chn_pediatric_cardiovascular_disorders_1.json", 50, "chn_pediatric_cardiovascular_disorders_1"),
            Triple("chn_pediatric_cardiovascular_disorders_2.json", 50, "chn_pediatric_cardiovascular_disorders_2"),
            Triple("chn_pediatric_congenital_heart_disease.json", 50, "chn_pediatric_congenital_heart_disease"),
            Triple("chn_pediatric_gi_gu_disorders.json", 50, "chn_pediatric_gi_gu_disorders"),
            Triple("chn_pediatric_endocrine_metabolic_1.json", 50, "chn_pediatric_endocrine_metabolic_1"),
            Triple("chn_pediatric_dev_nutrition_immunization_neonatal.json", 50, "chn_pediatric_dev_nutrition_immunization_neonatal"),
            Triple("chn_pediatric_fluid_electrolyte_mgmt.json", 50, "chn_pediatric_fluid_electrolyte_mgmt"),
            Triple("chn_pediatric_fluid_electrolyte_nutrition.json", 50, "chn_pediatric_fluid_electrolyte_nutrition"),
            Triple("chn_pediatric_endocrine_metabolic_2.json", 50, "chn_pediatric_endocrine_metabolic_2"),
            Triple("chn_pediatric_gi_hepatic_disorders.json", 50, "chn_pediatric_gi_hepatic_disorders"),
            Triple("chn_pediatric_endocrine_infectious_emergency.json", 50, "chn_pediatric_endocrine_infectious_emergency"),
            Triple("chn_pediatric_growth_dev_nutrition_immunization.json", 50, "chn_pediatric_growth_dev_nutrition_immunization"),
            Triple("chn_pediatric_meningitis_seizures_1.json", 50, "chn_pediatric_meningitis_seizures_1"),
            Triple("chn_pediatric_immunization_communicable.json", 50, "chn_pediatric_immunization_communicable"),
            Triple("chn_pediatric_hematology_oncology_1.json", 50, "chn_pediatric_hematology_oncology_1"),
            Triple("chn_pediatric_neurologic_msk_1.json", 50, "chn_pediatric_neurologic_msk_1"),
            Triple("chn_pediatric_neurologic_seizure.json", 50, "chn_pediatric_neurologic_seizure"),
            Triple("chn_pediatric_msk_neuromuscular.json", 50, "chn_pediatric_msk_neuromuscular"),
            Triple("chn_pediatric_hematology_oncology_2.json", 50, "chn_pediatric_hematology_oncology_2"),
            Triple("chn_pediatric_hematology_oncology_3.json", 50, "chn_pediatric_hematology_oncology_3"),
            Triple("chn_pediatric_heme_onco_endo_infectious.json", 50, "chn_pediatric_heme_onco_endo_infectious"),
            Triple("chn_pediatric_pneumonia_1.json", 50, "chn_pediatric_pneumonia_1"),
            Triple("chn_pediatric_neurologic_msk_2.json", 50, "chn_pediatric_neurologic_msk_2"),
            Triple("chn_pediatric_renal_gu_1.json", 50, "chn_pediatric_renal_gu_1"),
            Triple("chn_vital_signs_assessment.json", 50, "chn_vital_signs_assessment"),
            Triple("chn_pediatric_renal_gu_2.json", 50, "chn_pediatric_renal_gu_2"),
            Triple("chn_pneumonia_in_children_2.json", 25, "chn_pneumonia_in_children_2"),
            Triple("chn_tetralogy_of_fallot.json", 50, "chn_tetralogy_of_fallot"),
            Triple("chn_pediatric_respiratory_cardiovascular.json", 50, "chn_pediatric_respiratory_cardiovascular"),
            Triple("chn_pediatric_meningitis_seizures_2.json", 12, "chn_pediatric_meningitis_seizures_2"),
            Triple("chn_pediatric_respiratory_airway.json", 50, "chn_pediatric_respiratory_airway"),
            Triple("chn_pediatric_respiratory_disorders.json", 50, "chn_pediatric_respiratory_disorders")
        )
        val childHealthDir = File(assetsDir, "subject_wise_mock_test/child_health_nursing_pediatrics_mock_test")
        assertEquals(
            childHealthTopics.size,
            childHealthDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        for ((fileName, expectedCount, expectedTag) in childHealthTopics) {
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "subject_wise_mock_test/child_health_nursing_pediatrics_mock_test",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { fileName },
                tagPattern = { expectedTag },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }

        val psychiatricMhnTopics = listOf(
            Triple("adhd.json", 8, "PSY_ADHD_MOCK_1"),
            Triple("alcohol_withdrawal.json", 8, "PSY_ALCOHOL_WITHDRAWAL_MOCK_1"),
            Triple("alogia.json", 8, "PSY_ALOGIA_MOCK_1"),
            Triple("anhedonia.json", 8, "PSY_ANHEDONIA_MOCK_1"),
            Triple("anorexia_nervosa.json", 8, "PSY_ANOREXIA_NERVOSA_MOCK_1"),
            Triple("antidepressants_ssri_snri_tca.json", 8, "PSY_ANTIDEPRESSANTS_SSRI_SNRI_TCA_MOCK_1"),
            Triple("antidepressants_maoi.json", 8, "PSY_ANTIDEPRESSANTS_MAOI_MOCK_1"),
            Triple("antipsychotic_drugs.json", 8, "PSY_ANTIPSYCHOTIC_DRUGS_MOCK_1"),
            Triple("anxiety_disorder.json", 8, "PSY_ANXIETY_DISORDER_MOCK_1"),
            Triple("avolition.json", 8, "PSY_AVOLITION_MOCK_1"),
            Triple("binge_eating.json", 8, "PSY_BINGE_EATING_MOCK_1"),
            Triple("bipolar_disorders.json", 8, "PSY_BIPOLAR_DISORDERS_MOCK_1"),
            Triple("catatonia.json", 10, "PSY_CATATONIA_MOCK_1"),
            Triple("cognitive_development.json", 8, "PSY_COGNITIVE_DEVELOPMENT_MOCK_1"),
            Triple("cognitive_impairment.json", 8, "PSY_COGNITIVE_IMPAIRMENT_MOCK_1"),
            Triple("community_mental_health_nursing.json", 8, "PSY_COMMUNITY_MHN_MOCK_1"),
            Triple("defense_mechanisms.json", 8, "PSY_DEFENSE_MECHANISMS_MOCK_1"),
            Triple("delirium.json", 8, "PSY_DELIRIUM_MOCK_1"),
            Triple("delusion.json", 8, "PSY_DELUSION_MOCK_1"),
            Triple("depression.json", 8, "PSY_DEPRESSION_MOCK_1"),
            Triple("disabled_care.json", 8, "PSY_DISABLED_CARE_MOCK_1"),
            Triple("ect.json", 8, "PSY_ECT_MOCK_1"),
            Triple("elation.json", 8, "PSY_ELATION_MOCK_1"),
            Triple("hypochondriasis.json", 8, "PSY_HYPOCHONDRIASIS_MOCK_1"),
            Triple("important_terminology.json", 8, "PSY_IMPORTANT_TERMINOLOGY_MOCK_1"),
            Triple("lithium.json", 8, "PSY_LITHIUM_MOCK_1"),
            Triple("mania.json", 8, "PSY_MANIA_MOCK_1"),
            Triple("mse.json", 8, "PSY_MSE_MOCK_1"),
            Triple("ocd.json", 8, "PSY_OCD_MOCK_1"),
            Triple("odd_conduct_social_anxiety.json", 15, "PSY_ODD_CD_SAD_MOCK_1"),
            Triple("personality.json", 8, "PSY_PERSONALITY_MOCK_1"),
            Triple("personality_disorders.json", 8, "PSY_PERSONALITY_DISORDERS_MOCK_1"),
            Triple("phobia.json", 8, "PSY_PHOBIA_MOCK_1"),
            Triple("positive_reinforcement_techniques.json", 8, "PSY_POSITIVE_REINFORCEMENT_MOCK_1"),
            Triple("ptsd.json", 8, "PSY_PTSD_MOCK_1"),
            Triple("psychosexual_theory.json", 8, "PSY_PSYCHOSEXUAL_THEORY_MOCK_1"),
            Triple("psychosocial_stages.json", 8, "PSY_PSYCHOSOCIAL_STAGES_MOCK_1"),
            Triple("schizophrenia.json", 8, "PSY_SCHIZOPHRENIA_MOCK_1"),
            Triple("sexual_disorder.json", 8, "PSY_SEXUAL_DISORDER_MOCK_1"),
            Triple("suicide.json", 8, "PSY_SUICIDE_MOCK_1"),
            Triple("trichotillomania.json", 8, "PSY_TRICHOTILLOMANIA_MOCK_1"),
            Triple("wernicke_korsakoff.json", 8, "PSY_WERNICKE_KORSAKOFF_MOCK_1")
        )
        val psychiatricDir = File(assetsDir, "subject_wise_mock_test/psychiatric_mhn_mock_test")
        assertEquals(
            psychiatricMhnTopics.size,
            psychiatricDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        for ((fileName, expectedCount, expectedTag) in psychiatricMhnTopics) {
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "subject_wise_mock_test/psychiatric_mhn_mock_test",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { fileName },
                tagPattern = { expectedTag },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }

        val nursingFoundationTopics = listOf(
            Triple("basics_of_infection.json", 50, "NF_BASICS_OF_INFECTION_MOCK_1"),
            Triple("biomedical_waste_management.json", 50, "NF_BMW_MOCK_1"),
            Triple("care_of_patient_with_cvp_lines.json", 50, "NF_CVP_LINES_MOCK_1"),
            Triple("gait_analysis_ambulation.json", 50, "NF_GAIT_ANALYSIS_MOCK_1"),
            Triple("blood_sampling_venipuncture_abg.json", 50, "NF_BLOOD_SAMPLING_MOCK_1"),
            Triple("cvp_dressing.json", 50, "NF_CVP_DRESSING_MOCK_1"),
            Triple("ett_and_tt_care.json", 50, "NF_ETT_TT_CARE_MOCK_1"),
            Triple("chest_tube_thoracostomy_drainage.json", 50, "NF_CHEST_TUBE_MOCK_1"),
            Triple("hand_hygiene.json", 50, "NF_HAND_HYGIENE_MOCK_1"),
            Triple("crutch_walking.json", 50, "NF_CRUTCH_WALKING_MOCK_1"),
            Triple("patient_restraints_safety.json", 50, "NF_RESTRAINTS_SAFETY_MOCK_1"),
            Triple("ng_tube_care_feeding.json", 50, "NF_NG_TUBE_MOCK_1"),
            Triple("aerosol_generating_procedure.json", 50, "NF_AGP_MOCK_1"),
            Triple("standard_transmission_precautions.json", 50, "NF_PRECAUTIONS_MOCK_1"),
            Triple("nursing_foundations_part_2.json", 50, "NF_PART_2_MOCK_1"),
            Triple("basics_of_infection_hand_hygiene.json", 50, "NF_INFECTION_HAND_HYGIENE_MOCK_1"),
            Triple("pressure_ulcer_cpr_positions_bmi_terms.json", 50, "NF_ULCER_CPR_POSITIONS_BMI_MOCK_1"),
            Triple("bmw_precautions_agp_ppe.json", 50, "NF_BMW_PRECAUTIONS_AGP_PPE_MOCK_1"),
            Triple("oxygen_therapy_delivery_devices.json", 50, "NF_OXYGEN_THERAPY_MOCK_1"),
            Triple("oxygen_sampling_airway_transfusion_iv_catheter.json", 50, "NF_OXYGEN_AIRWAY_IV_CATHETER_MOCK_1"),
            Triple("personal_protective_equipment.json", 50, "NF_PPE_MOCK_1"),
            Triple("crutch_gait_restraints_ng_cvp_chest_tube.json", 50, "NF_MOBILITY_TUBES_CVP_CHEST_MOCK_1"),
            Triple("nursing_foundations_part_1.json", 50, "NF_PART_1_MOCK_1"),
            Triple("cpr_one_liners_resuscitation.json", 50, "NF_CPR_ONE_LINERS_MOCK_1"),
            Triple("shockable_rhythms_defibrillation.json", 50, "NF_SHOCKABLE_RHYTHMS_MOCK_1"),
            Triple("therapeutic_clinical_positions.json", 50, "NF_THERAPEUTIC_POSITIONS_MOCK_1"),
            Triple("physical_examination_technique.json", 50, "NF_PHYSICAL_EXAM_TECHNIQUE_MOCK_1"),
            Triple("rule_of_nines_burn_tbsa.json", 50, "NF_RULE_OF_NINES_MOCK_1"),
            Triple("bmi_formula_nutritional_assessment.json", 50, "NF_BMI_NUTRITIONAL_MOCK_1"),
            Triple("cleaning_electronic_thermometers.json", 50, "NF_CLEANING_THERMOMETERS_MOCK_1"),
            Triple("important_clinical_terminology.json", 50, "NF_CLINICAL_TERMINOLOGY_MOCK_1")
        )
        val nfDir = File(assetsDir, "subject_wise_mock_test/nursing_foundation_mock_test")
        assertEquals(
            nursingFoundationTopics.size,
            nfDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        for ((fileName, expectedCount, expectedTag) in nursingFoundationTopics) {
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "subject_wise_mock_test/nursing_foundation_mock_test",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { fileName },
                tagPattern = { expectedTag },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }

        val chnTopics = listOf(
            Triple("introduction_chn_health_indicators.json", 50, "CHN_INTRO_HEALTH_INDICATORS_MOCK_1"),
            Triple("elements_principles_phc.json", 50, "CHN_ELEMENTS_PRINCIPLES_PHC_MOCK_1"),
            Triple("health_systems_committees_india.json", 50, "CHN_HEALTH_SYSTEMS_COMMITTEES_MOCK_1"),
            Triple("communicable_diseases_epidemiology.json", 50, "CHN_COMMUNICABLE_DISEASES_MOCK_1"),
            Triple("noncommunicable_diseases_ncds.json", 50, "CHN_NCDS_SCREENING_CONTROL_MOCK_1"),
            Triple("national_health_programs_agencies.json", 50, "CHN_NATIONAL_HEALTH_PROGRAMS_MOCK_1"),
            Triple("vaccination_immunization_cold_chain.json", 50, "CHN_VACCINATION_COLD_CHAIN_MOCK_1"),
            Triple("demography_vital_statistics.json", 50, "CHN_DEMOGRAPHY_VITAL_STATS_MOCK_1"),
            Triple("family_planning_india.json", 50, "CHN_FAMILY_PLANNING_INDIA_MOCK_1"),
            Triple("environmental_health_sanitation_bmw.json", 50, "CHN_ENVIRONMENTAL_HEALTH_BMW_MOCK_1"),
            Triple("nutrition_public_health_food_safety.json", 50, "CHN_NUTRITION_PUBLIC_HEALTH_MOCK_1")
        )
        val chnDir = File(assetsDir, "subject_wise_mock_test/community_health_nursing_mock_test")
        assertEquals(
            chnTopics.size,
            chnDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        for ((fileName, expectedCount, expectedTag) in chnTopics) {
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "subject_wise_mock_test/community_health_nursing_mock_test",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { fileName },
                tagPattern = { expectedTag },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }

        val pharmTopics = listOf(
            Triple("introduction_to_pharmacology.json", 52, "PHARM_INTRO_MOCK_1"),
            Triple("central_nervous_system_pharmacology.json", 52, "PHARM_CNS_MOCK_1"),
            Triple("emergency_resuscitation_drugs.json", 52, "PHARM_EMERGENCY_DRUGS_MOCK_1"),
            Triple("general_local_anesthetics.json", 52, "PHARM_ANESTHETICS_MOCK_1"),
            Triple("cardiovascular_system_pharmacology.json", 50, "PHARM_CVS_MOCK_1"),
            Triple("respiratory_system_pharmacology.json", 50, "PHARM_RESPIRATORY_MOCK_1"),
            Triple("antimanic_antipsychotic_drugs.json", 50, "PHARM_ANTIMANIC_ANTIPSYCHOTIC_MOCK_1"),
            Triple("antidepressant_pharmacology.json", 50, "PHARM_ANTIDEPRESSANTS_MOCK_1"),
            Triple("sedatives_hypnotics_pharmacology.json", 50, "PHARM_SEDATIVES_HYPNOTICS_MOCK_1"),
            Triple("opioid_analgesics_antagonists.json", 50, "PHARM_OPIOIDS_MOCK_1"),
            Triple("endocrinology_pharmacology.json", 50, "PHARM_ENDOCRINOLOGY_MOCK_1"),
            Triple("antimicrobial_pharmacology.json", 50, "PHARM_ANTIMICROBIALS_MOCK_1"),
            Triple("nsaids_pharmacology.json", 50, "PHARM_NSAIDS_MOCK_1"),
            Triple("antitumor_drugs_corticosteroids.json", 50, "PHARM_ANTITUMOR_STEROIDS_MOCK_1"),
            Triple("anticoagulants_antihistamines.json", 50, "PHARM_ANTICOAGULANTS_ANTIHISTAMINES_MOCK_1"),
            Triple("gastrointestinal_system_pharmacology.json", 50, "PHARM_GI_MOCK_1"),
            Triple("antiepileptic_drugs.json", 50, "PHARM_ANTIEPILEPTICS_MOCK_1"),
            Triple("renal_system_diuretics_pharmacology.json", 50, "PHARM_RENAL_DIURETICS_MOCK_1"),
            Triple("clinical_toxicology_antidotes.json", 50, "PHARM_TOXICOLOGY_ANTIDOTES_MOCK_1")
        )
        val pharmDir = File(assetsDir, "subject_wise_mock_test/pharmacology_mock_test")
        assertEquals(
            pharmTopics.size,
            pharmDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        for ((fileName, expectedCount, expectedTag) in pharmTopics) {
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "subject_wise_mock_test/pharmacology_mock_test",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { fileName },
                tagPattern = { expectedTag },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }

        val anatTopics = listOf(
            Triple("human_embryology_developmental_anatomy.json", 100, "ANAT_EMBRYOLOGY_MOCK_1"),
            Triple("cartilage_structure_pathology.json", 100, "ANAT_CARTILAGE_MOCK_1"),
            Triple("skin_anatomy_physiology.json", 100, "ANAT_SKIN_MOCK_1"),
            Triple("human_anatomy_surface_landmarks.json", 100, "ANAT_SURFACE_LANDMARKS_MOCK_1"),
            Triple("cardiovascular_anatomy_physiology.json", 100, "ANAT_CVS_MOCK_1"),
            Triple("respiratory_anatomy_physiology.json", 100, "ANAT_RESPIRATORY_MOCK_1"),
            Triple("gastrointestinal_anatomy_physiology.json", 100, "ANAT_GI_MOCK_1"),
            Triple("musculoskeletal_anatomy_physiology.json", 100, "ANAT_MUSCULOSKELETAL_MOCK_1"),
            Triple("endocrine_anatomy_physiology.json", 100, "ANAT_ENDOCRINE_MOCK_1"),
            Triple("muscular_system_neuromuscular_physiology.json", 100, "ANAT_MUSCULAR_MOCK_1"),
            Triple("general_anatomy_basic_histology.json", 100, "ANAT_HISTOLOGY_MOCK_1"),
            Triple("reproductive_system_embryology.json", 100, "ANAT_REPRODUCTIVE_EMBRYOLOGY_MOCK_1"),
            Triple("nervous_system_neurophysiology_senses.json", 100, "ANAT_NEURO_SENSES_MOCK_1"),
            Triple("endocrine_system_hormonal_regulation.json", 100, "ANAT_HORMONAL_REGULATION_MOCK_1"),
            Triple("cardiovascular_blood_hematology.json", 100, "ANAT_BLOOD_HEMATOLOGY_MOCK_1"),
            Triple("cardiovascular_heart_hemodynamics.json", 100, "ANAT_HEART_HEMODYNAMICS_MOCK_1"),
            Triple("respiratory_system_gas_exchange.json", 100, "ANAT_GAS_EXCHANGE_MOCK_1"),
            Triple("digestive_system_gi_physiology.json", 100, "ANAT_GI_PHYSIOLOGY_MOCK_1"),
            Triple("renal_system_fluid_acid_base.json", 100, "ANAT_RENAL_ACID_BASE_MOCK_1"),
            Triple("reproductive_developmental_physiology.json", 100, "ANAT_REPRODUCTIVE_DEV_MOCK_1"),
            Triple("integumentary_cell_tissue_physiology.json", 100, "ANAT_INTEGUMENTARY_CELL_MOCK_1"),
            Triple("skeletal_system_osteology_articulations.json", 15, "ANAT_SKELETAL_OSTEOLOGY_MOCK_1"),
            Triple("muscular_system_neuromuscular_drill.json", 15, "ANAT_MUSCULAR_DRILL_MOCK_1")
        )
        val anatDir = File(assetsDir, "subject_wise_mock_test/anatomy_and_physiology_mock_test")
        assertEquals(
            anatTopics.size,
            anatDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        for ((fileName, expectedCount, expectedTag) in anatTopics) {
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "subject_wise_mock_test/anatomy_and_physiology_mock_test",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { fileName },
                tagPattern = { expectedTag },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }

        val biochemTopics = listOf(
            Triple("amino_acids.json", 50, "subject_biochem_amino_acids"),
            Triple("body_minerals.json", 50, "subject_biochem_body_minerals"),
            Triple("fats_lipids.json", 50, "subject_biochem_fats_lipids"),
            Triple("immunochemistry.json", 50, "subject_biochem_immunochemistry"),
            Triple("therapeutic_diets.json", 50, "subject_biochem_therapeutic_diets"),
            Triple("isoenzymes_plasma_enzymes.json", 50, "subject_biochem_isoenzymes"),
            Triple("miscellaneous_topics.json", 50, "subject_biochem_miscellaneous"),
            Triple("organ_function_tests.json", 50, "subject_biochem_organ_function_tests"),
            Triple("blood_collection_tubes.json", 50, "subject_biochem_blood_collection_tubes"),
            Triple("carbohydrates_and_proteins.json", 50, "subject_biochem_carbs_proteins"),
            Triple("cell_structure_and_functions.json", 50, "subject_biochem_cell_structure"),
            Triple("vitamins_and_diseases.json", 50, "subject_biochem_vitamins")
        )
        val biochemDir = File(assetsDir, "subject_wise_mock_test/biochemistry_and_nutrition_mock_test")
        assertEquals(
            biochemTopics.size,
            biochemDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        for ((fileName, expectedCount, expectedTag) in biochemTopics) {
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "subject_wise_mock_test/biochemistry_and_nutrition_mock_test",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { fileName },
                tagPattern = { expectedTag },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }

        val microTopics = listOf(
            Triple("topic_1_basics_of_microbiology.json", 50, "subject_micro_basics"),
            Triple("topic_2_the_immune_system.json", 50, "subject_micro_immune_system"),
            Triple("topic_3_disinfection_and_sterilization.json", 50, "subject_micro_disinfection_sterilization"),
            Triple("topic_4_general_bacteriology.json", 50, "subject_micro_general_bacteriology"),
            Triple("topic_5_gram_positive_vs_gram_negative.json", 50, "subject_micro_gram_pos_neg")
        )
        val microDir = File(assetsDir, "subject_wise_mock_test/microbiology_mock_test")
        assertEquals(
            microTopics.size,
            microDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        for ((fileName, expectedCount, expectedTag) in microTopics) {
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "subject_wise_mock_test/microbiology_mock_test",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { fileName },
                tagPattern = { expectedTag },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }


        val neduTopics = listOf(
            Triple("communication.json", 55, "subject_nedu_communication"),
            Triple("curriculum.json", 55, "subject_nedu_curriculum"),
            Triple("emotional_intelligence.json", 55, "subject_nedu_emotional_intelligence"),
            Triple("evidence_based_teaching.json", 55, "subject_nedu_evidence_based_teaching"),
            Triple("interpersonal_relationship.json", 55, "subject_nedu_interpersonal_relationship"),
            Triple("domains_of_taxonomy.json", 50, "subject_nedu_domains_of_taxonomy"),
            Triple("introduction_to_nursing_education.json", 49, "subject_nedu_intro_nursing_education"),
            Triple("philosophy_in_education.json", 45, "subject_nedu_philosophy_in_education"),
            Triple("teaching_learning_process.json", 49, "subject_nedu_teaching_learning_process"),
            Triple("operating_theatre_nursing.json", 50, "subject_nedu_ot_nursing"),
            Triple("pgi_domains_of_taxonomy.json", 30, "subject_nedu_pgi_domains_of_taxonomy"),
            Triple("pgi_introduction_to_nursing_education.json", 32, "subject_nedu_pgi_intro_nursing_education"),
            Triple("pgi_philosophy_in_education.json", 30, "subject_nedu_pgi_philosophy_in_education"),
            Triple("pgi_symposium_panel_av_aids.json", 28, "subject_nedu_pgi_symposium_av_aids"),
            Triple("pgi_teaching_learning_process.json", 11, "subject_nedu_pgi_teaching_learning_process")
        )
        val neduDir = File(assetsDir, "subject_wise_mock_test/nursing_education_mock_test")
        assertEquals(
            neduTopics.size,
            neduDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        for ((fileName, expectedCount, expectedTag) in neduTopics) {
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "subject_wise_mock_test/nursing_education_mock_test",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { fileName },
                tagPattern = { expectedTag },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }

        val targetNorcetSets = listOf(1, 2, 3, 5, 6, 7, 8, 9, 10, 11) + (12..25).toList()
        val targetNorcetDir = File(assetsDir, "target_norcet_1_prelims_series")
        assertEquals(
            targetNorcetSets.size,
            targetNorcetDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        for (setNum in targetNorcetSets) {
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "target_norcet_1_prelims_series",
                testCount = 1,
                questionsPerTest = 100,
                filePattern = { "target_norcet_set_$setNum.json" },
                tagPattern = { "TARGET_NORCET_SET_$setNum" },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }

        val nmlTopics = listOf(
            Triple("hospital_administrative_structure_statistics.json", 55, "subject_nml_hospital_admin_stats"),
            Triple("in_service_education.json", 55, "subject_nml_in_service_education"),
            Triple("management_process.json", 55, "subject_nml_management_process"),
            Triple("management_of_nursing_services.json", 55, "subject_nml_nursing_services"),
            Triple("modern_management_theories.json", 55, "subject_nml_modern_management_theories"),
            Triple("organizational_behavior_human_relations.json", 55, "subject_nml_org_behavior"),
            Triple("principles_of_management.json", 55, "subject_nml_principles"),
            Triple("transformational_transactional_leadership.json", 55, "subject_nml_leadership")
        )
        val nmlDir = File(assetsDir, "subject_wise_mock_test/nursing_management_and_leadership_mock_test")
        assertEquals(
            nmlTopics.size,
            nmlDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        for ((fileName, expectedCount, expectedTag) in nmlTopics) {
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "subject_wise_mock_test/nursing_management_and_leadership_mock_test",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { fileName },
                tagPattern = { expectedTag },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }

        val forensicTopics = listOf(
            Triple("forensic_antidotes_mock_test.json", 50, "subject_forensic_antidotes"),
            Triple("forensic_asphyxial_death_mock_test.json", 50, "subject_forensic_asphyxial_death"),
            Triple("forensic_bichats_mode_of_death_mock_test.json", 52, "subject_forensic_bichats_mode_of_death"),
            Triple("forensic_blast_injury_mock_test.json", 50, "subject_forensic_blast_injury"),
            Triple("forensic_death_mock_test.json", 52, "subject_forensic_death"),
            Triple("forensic_definitions_mock_test.json", 52, "subject_forensic_definitions"),
            Triple("forensic_drug_abuse_mock_test.json", 50, "subject_forensic_drug_abuse"),
            Triple("forensic_embalming_mock_test.json", 52, "subject_forensic_embalming"),
            Triple("forensic_toxicology_mock_test.json", 52, "subject_forensic_toxicology"),
            Triple("forensic_traumatology_mock_test.json", 50, "subject_forensic_traumatology"),
            Triple("forensic_maintenance_of_medical_record_mock_test.json", 52, "subject_forensic_maintenance_of_medical_record"),
            Triple("forensic_phobias_mock_test.json", 50, "subject_forensic_phobias"),
            Triple("forensic_pocso_act_mock_test.json", 50, "subject_forensic_pocso_act"),
            Triple("forensic_poisoning_mock_test.json", 52, "subject_forensic_poisoning"),
            Triple("forensic_postmortem_changes_mock_test.json", 52, "subject_forensic_postmortem_changes"),
            Triple("forensic_postmortem_techniques_mock_test.json", 52, "subject_forensic_postmortem_techniques"),
            Triple("forensic_important_terminology_mock_test.json", 50, "subject_forensic_important_terminology"),
            Triple("forensic_skull_fracture_mock_test.json", 50, "subject_forensic_skull_fracture"),
            Triple("forensic_snake_bite_mock_test.json", 50, "subject_forensic_snake_bite"),
            Triple("forensic_tattoo_mock_test.json", 52, "subject_forensic_tattoo")
        )
        val forensicDir = File(assetsDir, "subject_wise_mock_test/forensic_nursing_and_indian_laws_mock_test")
        assertEquals(
            forensicTopics.size,
            forensicDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        for ((fileName, expectedCount, expectedTag) in forensicTopics) {
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "subject_wise_mock_test/forensic_nursing_and_indian_laws_mock_test",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { fileName },
                tagPattern = { expectedTag },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }

        val obgTopics = listOf(
            Triple("subject_obg_bishop_score.json", 50, "Subject-OBG-Bishop-Score"),
            Triple("subject_obg_contraceptives.json", 55, "Subject-OBG-Contraceptives"),
            Triple("subject_obg_hormones.json", 50, "Subject-OBG-Hormones"),
            Triple("subject_obg_infertility.json", 50, "Subject-OBG-Infertility"),
            Triple("subject_obg_puerperium.json", 55, "Subject-OBG-Puerperium"),
            Triple("subject_obg_gynecological_disorders.json", 55, "Subject-OBG-Gynecology"),
            Triple("subject_obg_high_yield_pearls.json", 50, "Subject-OBG-High-Yield"),
            Triple("subject_obg_menstrual_cycle.json", 50, "Subject-OBG-Menstrual-Cycle"),
            Triple("subject_obg_infections_prolapse.json", 50, "Subject-OBG-Infections"),
            Triple("subject_obg_labor_partogram_pph.json", 60, "Subject-OBG-Labor-PPH"),
            Triple("subject_obg_fetus_pregnancy_basics.json", 55, "Subject-OBG-Fetus-Basics"),
            Triple("subject_obg_bleeding_hypertension.json", 60, "Subject-OBG-Bleeding-HTN"),
            Triple("subject_obg_anemia_rh_negative.json", 55, "Subject-OBG-Anemia-Rh")
        )
        val obgDir = File(assetsDir, "subject_wise_mock_test/obg_test_mock_test")
        assertEquals(
            obgTopics.size,
            obgDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        for ((fileName, expectedCount, expectedTag) in obgTopics) {
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "subject_wise_mock_test/obg_test_mock_test",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { fileName },
                tagPattern = { expectedTag },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }

        val nrTopics = listOf(
            Triple("subject_nr_basics.json", 50, "Subject-NR-Basics"),
            Triple("subject_nr_literature_review.json", 49, "Subject-NR-Literature-Review"),
            Triple("subject_nr_hypothesis_assumptions.json", 43, "Subject-NR-Hypothesis"),
            Triple("subject_nr_approaches_designs.json", 50, "Subject-NR-Designs"),
            Triple("subject_nr_sample_sampling.json", 50, "Subject-NR-Sampling"),
            Triple("subject_nr_data_collection.json", 50, "Subject-NR-Data-Collection"),
            Triple("subject_nr_pilot_study.json", 50, "Subject-NR-Pilot-Study"),
            Triple("subject_nr_analysis_of_data.json", 50, "Subject-NR-Analysis-Data"),
            Triple("subject_nr_statistics.json", 50, "Subject-NR-Statistics"),
            Triple("subject_nr_normal_distribution.json", 48, "Subject-NR-Normal-Dist"),
            Triple("subject_nr_analysis_interpretations.json", 50, "Subject-NR-Interpretations"),
            Triple("subject_nr_communication_findings.json", 50, "Subject-NR-Communication")
        )
        val nrDir = File(assetsDir, "subject_wise_mock_test/nursing_research_and_statistics_mock_test")
        assertEquals(
            nrTopics.size,
            nrDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        for ((fileName, expectedCount, expectedTag) in nrTopics) {
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "subject_wise_mock_test/nursing_research_and_statistics_mock_test",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { fileName },
                tagPattern = { expectedTag },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }
    }

    @Test
    fun norcetMsnMockSeriesAreUniqueAndValid() {
        val assetsDir = locateAssetsDir()
        val seenIds = mutableSetOf<Int>()
        val seenStems = mutableSetOf<String>()
        val setCounts = listOf(82, 81, 76, 80, 79, 85, 86, 83)
        val norcetMsnDir = File(assetsDir, "norcet_mock_test/msn_mock_test")
        assertEquals(
            setCounts.size,
            norcetMsnDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        setCounts.forEachIndexed { idx, expectedCount ->
            val setNum = idx + 1
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "norcet_mock_test/msn_mock_test",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { "set_$setNum.json" },
                tagPattern = { "NORCET_MSN_MOCK_SET_$setNum" },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }
    }

    @Test
    fun norcetNursingFoundationSeriesAreUniqueAndValid() {
        val assetsDir = locateAssetsDir()
        val seenIds = mutableSetOf<Int>()
        val seenStems = mutableSetOf<String>()
        val setCounts = listOf(50, 50, 50, 50)
        val norcetNfDir = File(assetsDir, "norcet_mock_test/nursing_foundation")
        assertEquals(
            setCounts.size,
            norcetNfDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        setCounts.forEachIndexed { idx, expectedCount ->
            val setNum = idx + 1
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "norcet_mock_test/nursing_foundation",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { "set_$setNum.json" },
                tagPattern = { "NORCET_NF_MOCK_SET_$setNum" },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }
    }

    @Test
    fun norcetPsychiatricSeriesAreUniqueAndValid() {
        val assetsDir = locateAssetsDir()
        val seenIds = mutableSetOf<Int>()
        val seenStems = mutableSetOf<String>()
        val setCounts = listOf(35, 39, 42, 36, 42, 42, 19)
        val norcetPsyDir = File(assetsDir, "norcet_mock_test/psychiatric")
        assertEquals(
            setCounts.size,
            norcetPsyDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }?.size
        )
        setCounts.forEachIndexed { idx, expectedCount ->
            val setNum = idx + 1
            verifyFolder(
                assetsDir = assetsDir,
                folderName = "norcet_mock_test/psychiatric",
                testCount = 1,
                questionsPerTest = expectedCount,
                filePattern = { "set_$setNum.json" },
                tagPattern = { "NORCET_PSY_MOCK_SET_$setNum" },
                seenIds = seenIds,
                seenStems = seenStems
            )
        }
    }
}
