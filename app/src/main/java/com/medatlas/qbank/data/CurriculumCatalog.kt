package com.medatlas.qbank.data

import androidx.compose.ui.graphics.Color

data class MedicalSubject(
    val id: String,
    val name: String,
    val code: String,
    val phase: String,
    val color: Color,
    val darkColor: Color,
    val track: String = "inicet" // "inicet" or "usmle"
)

data class CoreBtrBlock(
    val id: String,
    val title: String,
    val focus: String,
    val topics: String,
    val color: Color,
    val blankPdfDriveId: String,
    val annotPdfDriveId: String
)

data class CoreBtrScheduleWeek(
    val week: String,
    val title: String,
    val detail: String
)

data class CoreBtrVideo(
    val id: String,
    val title: String,
    val blockId: String,
    val subject: String,
    val driveId: String,
    val size: String,
    val customUrl: String = ""
)

data class PdfDocumentItem(
    val id: String,
    val blockId: String,
    val variant: String, // "blank", "annot", "local"
    val title: String,
    val driveId: String,
    val downloadUrl: String,
    val isLocal: Boolean = false
)

data class FreeMedicalRef(
    val name: String,
    val desc: String,
    val url: String
)

data class FocusSpecies(
    val id: String,
    val name: String,
    val shortName: String,
    val leafPrimary: Color,
    val leafSecondary: Color,
    val blossomColor: Color
)

data class ClinicalConceptSeed(
    val key: String,
    val label: String,
    val type: String // "disease" or "symptom"
)

object CurriculumCatalog {

    val SUBJECTS: List<MedicalSubject> = listOf(
        MedicalSubject("anatomy", "Anatomy", "SUB-01", "Pre-Clinical", Color(0xFFC0392B), Color(0xFF641E16)),
        MedicalSubject("physiology", "Physiology", "SUB-02", "Pre-Clinical", Color(0xFF1A5276), Color(0xFF0E2F44)),
        MedicalSubject("biochemistry", "Biochemistry", "SUB-03", "Pre-Clinical", Color(0xFF117A65), Color(0xFF0B4A3E)),
        MedicalSubject("pathology", "Pathology", "SUB-04", "Para-Clinical", Color(0xFF884EA0), Color(0xFF4A235A)),
        MedicalSubject("pharmacology", "Pharmacology", "SUB-05", "Para-Clinical", Color(0xFFD35400), Color(0xFF6E2C00)),
        MedicalSubject("microbiology", "Microbiology", "SUB-06", "Para-Clinical", Color(0xFF1E8449), Color(0xFF0E4D29)),
        MedicalSubject("fmt", "Forensic Medicine", "SUB-07", "Para-Clinical", Color(0xFF5D7A96), Color(0xFF2E4053)),
        MedicalSubject("psm", "PSM", "SUB-08", "Para-Clinical", Color(0xFF9A7D0A), Color(0xFF5B4A06)),
        MedicalSubject("ent", "ENT", "SUB-09", "Clinical", Color(0xFF2471A3), Color(0xFF154360)),
        MedicalSubject("ophthalmology", "Ophthalmology", "SUB-10", "Clinical", Color(0xFF148F77), Color(0xFF0B5345)),
        MedicalSubject("medicine", "Medicine", "SUB-11", "Clinical", Color(0xFF1A5276), Color(0xFF0E2F44)),
        MedicalSubject("surgery", "Surgery", "SUB-12", "Clinical", Color(0xFFB03A2E), Color(0xFF641E16)),
        MedicalSubject("obg", "Obstetrics & Gynaecology", "SUB-13", "Clinical", Color(0xFF7D3C98), Color(0xFF4A235A)),
        MedicalSubject("paediatrics", "Paediatrics", "SUB-14", "Clinical", Color(0xFFD4AC0D), Color(0xFF7D6608)),
        MedicalSubject("orthopaedics", "Orthopaedics", "SUB-15", "Clinical", Color(0xFFBA4A00), Color(0xFF6E2C00)),
        MedicalSubject("dermatology", "Dermatology", "SUB-16", "Clinical", Color(0xFFA93226), Color(0xFF641E16)),
        MedicalSubject("psychiatry", "Psychiatry", "SUB-17", "Clinical", Color(0xFF6C3483), Color(0xFF4A235A)),
        MedicalSubject("radiology", "Radiology", "SUB-18", "Clinical", Color(0xFF2E86C1), Color(0xFF1B4F72)),
        MedicalSubject("anaesthesia", "Anaesthesia", "SUB-19", "Clinical", Color(0xFF117A65), Color(0xFF0E4D3E))
    )

    // Dedicated USMLE Step 1 / Step 2 CK Organ-System & Foundational Track
    val USMLE_SUBJECTS: List<MedicalSubject> = listOf(
        MedicalSubject("usmle_cardio", "Cardiovascular", "US-01", "Organ System", Color(0xFFFF2E4D), Color(0xFF7A1123), "usmle"),
        MedicalSubject("usmle_resp", "Respiratory", "US-02", "Organ System", Color(0xFF00B4D8), Color(0xFF00556B), "usmle"),
        MedicalSubject("usmle_renal", "Renal & Urinary", "US-03", "Organ System", Color(0xFF3A86FF), Color(0xFF1B3F7A), "usmle"),
        MedicalSubject("usmle_gi", "Gastrointestinal", "US-04", "Organ System", Color(0xFFF59E0B), Color(0xFF784A04), "usmle"),
        MedicalSubject("usmle_endo", "Endocrine", "US-05", "Organ System", Color(0xFFA855F7), Color(0xFF4E1D7A), "usmle"),
        MedicalSubject("usmle_heme", "Heme / Oncology", "US-06", "Organ System", Color(0xFFEC4899), Color(0xFF751B48), "usmle"),
        MedicalSubject("usmle_neuro", "Neurology & Special Senses", "US-07", "Organ System", Color(0xFF6366F1), Color(0xFF2B2D7A), "usmle"),
        MedicalSubject("usmle_msk", "MSK & Dermatology", "US-08", "Organ System", Color(0xFFF97316), Color(0xFF7C3208), "usmle"),
        MedicalSubject("usmle_repro", "Reproductive", "US-09", "Organ System", Color(0xFFD946EF), Color(0xFF6B1D78), "usmle"),
        MedicalSubject("usmle_psych", "Behavioral & Psychiatry", "US-10", "Organ System", Color(0xFF8B5CF6), Color(0xFF41257A), "usmle"),
        MedicalSubject("usmle_immuno", "Immunology", "US-11", "Foundational", Color(0xFF10B981), Color(0xFF065F46), "usmle"),
        MedicalSubject("usmle_micro", "Microbiology (USMLE)", "US-12", "Foundational", Color(0xFF22C55E), Color(0xFF14532D), "usmle"),
        MedicalSubject("usmle_pharm", "General Pharmacology", "US-13", "Foundational", Color(0xFF06B6D4), Color(0xFF164E63), "usmle"),
        MedicalSubject("usmle_gen", "Biostats, Ethics & General", "US-14", "Foundational", Color(0xFFEAB308), Color(0xFF713F12), "usmle")
    )

    val ALL_SUBJECTS: List<MedicalSubject> = SUBJECTS + USMLE_SUBJECTS

    val SUBJECT_BY_ID: Map<String, MedicalSubject> = ALL_SUBJECTS.associateBy { it.id }

    val USMLE_ALIASES: Map<String, String> = mapOf(
        "cardiovascular" to "usmle_cardio", "cardiology" to "usmle_cardio", "cardio" to "usmle_cardio", "cvs" to "usmle_cardio", "heart" to "usmle_cardio",
        "respiratory" to "usmle_resp", "pulmonary" to "usmle_resp", "pulmonology" to "usmle_resp", "pulm" to "usmle_resp", "lungs" to "usmle_resp",
        "renal" to "usmle_renal", "nephrology" to "usmle_renal", "urinary" to "usmle_renal", "kidney" to "usmle_renal",
        "gastrointestinal" to "usmle_gi", "gastroenterology" to "usmle_gi", "hepatobiliary" to "usmle_gi", "gi" to "usmle_gi",
        "endocrine" to "usmle_endo", "endocrinology" to "usmle_endo", "endo" to "usmle_endo", "diabetes" to "usmle_endo",
        "hematology" to "usmle_heme", "oncology" to "usmle_heme", "heme" to "usmle_heme", "heme/onc" to "usmle_heme", "blood" to "usmle_heme",
        "neurology" to "usmle_neuro", "neuroscience" to "usmle_neuro", "neuro" to "usmle_neuro", "cns" to "usmle_neuro", "nervous system" to "usmle_neuro",
        "musculoskeletal" to "usmle_msk", "msk" to "usmle_msk", "rheumatology" to "usmle_msk", "connective tissue" to "usmle_msk",
        "reproductive" to "usmle_repro", "repro" to "usmle_repro", "obgyn" to "usmle_repro",
        "behavioral" to "usmle_psych", "psychiatry" to "usmle_psych", "psych" to "usmle_psych",
        "immunology" to "usmle_immuno", "immuno" to "usmle_immuno",
        "microbiology" to "usmle_micro", "micro" to "usmle_micro", "infectious disease" to "usmle_micro",
        "pharmacology" to "usmle_pharm", "pharm" to "usmle_pharm",
        "biostatistics" to "usmle_gen", "biostats" to "usmle_gen", "ethics" to "usmle_gen", "epidemiology" to "usmle_gen", "general principles" to "usmle_gen", "genetics" to "usmle_gen"
    )

    val SUBJECT_ALIASES: Map<String, String> = mapOf(
        "anatomy" to "anatomy", "anat" to "anatomy",
        "physiology" to "physiology", "physio" to "physiology",
        "biochemistry" to "biochemistry", "biochem" to "biochemistry",
        "pathology" to "pathology", "path" to "pathology", "patho" to "pathology",
        "pharmacology" to "pharmacology", "pharma" to "pharmacology", "pharm" to "pharmacology",
        "microbiology" to "microbiology", "micro" to "microbiology",
        "forensic medicine and toxicology" to "fmt", "forensic medicine" to "fmt", "forensic med" to "fmt", "forensic" to "fmt", "fmt" to "fmt",
        "preventive and social medicine" to "psm", "community medicine" to "psm", "community med" to "psm", "psm" to "psm", "spm" to "psm",
        "otorhinolaryngology" to "ent", "ear nose and throat" to "ent", "ear, nose & throat" to "ent", "ear nose throat" to "ent", "e.n.t." to "ent", "e.n.t" to "ent", "ent" to "ent",
        "ophthalmology" to "ophthalmology", "opthalmology" to "ophthalmology", "ophtha" to "ophthalmology", "ophthal" to "ophthalmology", "opthal" to "ophthalmology",
        "general medicine" to "medicine", "internal medicine" to "medicine", "medicine" to "medicine", "med" to "medicine",
        "general surgery" to "surgery", "surgery" to "surgery", "surg" to "surgery",
        "obstetrics & gynaecology" to "obg", "obstetrics & gynecology" to "obg",
        "obstetrics and gynaecology" to "obg", "obstetrics and gynecology" to "obg",
        "obs & gynae" to "obg", "obs gynae" to "obg", "obs & gyn" to "obg", "obs and gyn" to "obg",
        "obstetrics" to "obg", "gynaecology" to "obg", "gynecology" to "obg", "obgyn" to "obg", "obgy" to "obg", "obg" to "obg",
        "paediatrics" to "paediatrics", "pediatrics" to "paediatrics", "paediatric" to "paediatrics", "pediatric" to "paediatrics", "paeds" to "paediatrics", "peds" to "paediatrics",
        "orthopaedics" to "orthopaedics", "orthopedics" to "orthopaedics", "orthopaedic" to "orthopaedics", "orthopedic" to "orthopaedics", "ortho" to "orthopaedics",
        "dermatology" to "dermatology", "skin & vd" to "dermatology", "skin and vd" to "dermatology", "venereology" to "dermatology", "derma" to "dermatology", "derm" to "dermatology", "skin" to "dermatology",
        "psychiatry" to "psychiatry", "psych" to "psychiatry",
        "radiodiagnosis" to "radiology", "radiology" to "radiology", "radio" to "radiology",
        "anaesthesiology" to "anaesthesia", "anesthesiology" to "anaesthesia", "anaesthesia" to "anaesthesia", "anesthesia" to "anaesthesia", "anasthesia" to "anaesthesia", "anesth" to "anaesthesia"
    )

    val INSTITUTES = listOf(
        "Marrow", "PrepLadder", "DAMS", "DBMCI / Bhatia", "Cerebellum",
        "BTR", "UWorld", "NBME", "Amboss", "First Aid", "Pathoma / Sketchy", "Anki", "Custom"
    )

    val INSTITUTE_COLORS: Map<String, Color> = mapOf(
        "Marrow" to Color(0xFF2E86C1),
        "PrepLadder" to Color(0xFF14B8A6),
        "DAMS" to Color(0xFFE74C3C),
        "UWorld" to Color(0xFF3A86FF),
        "NBME" to Color(0xFF8B5CF6),
        "Amboss" to Color(0xFF10B981),
        "Pathoma / Sketchy" to Color(0xFFF59E0B),
        "DBMCI / Bhatia" to Color(0xFFA855F7),
        "Cerebellum" to Color(0xFFF97316),
        "BTR" to Color(0xFFEAB308),
        "First Aid" to Color(0xFF38BDF8),
        "UWorld / Amboss" to Color(0xFF64748B),
        "Anki" to Color(0xFFC084FC),
        "Custom" to Color(0xFF94A3B8)
    )

    val ERROR_REASONS = listOf(
        "err_silly" to "Silly Mistake",
        "err_memory" to "Memory Lapse",
        "err_concept" to "Concept Gap",
        "err_misread" to "Misread Stem"
    )

    val FOCUS_SPECIES = listOf(
        FocusSpecies("cedar", "Clinical Cedar", "Cedar", Color(0xFF2ECC71), Color(0xFF1E8449), Color(0xFFFEF08A)),
        FocusSpecies("sakura", "Sakura Synapse", "Sakura", Color(0xFFF48FB1), Color(0xFFD81B60), Color(0xFFFCE7F3)),
        FocusSpecies("ginkgo", "Ginkgo Focus", "Ginkgo", Color(0xFFF4D03F), Color(0xFFD4AC0D), Color(0xFFFEF9C3)),
        FocusSpecies("cypress", "Emerald Cypress", "Cypress", Color(0xFF2DD4BF), Color(0xFF117A65), Color(0xFFCCFBF1))
    )

    val COREBTR_BLOCKS: List<CoreBtrBlock> = listOf(
        CoreBtrBlock("cvs", "Cardiovascular System", "Integrated CVS", "Anti-arrhythmics, MI Timeline, ECG criteria, Valvular Murmurs", Color(0xFFC0392B), "1XUebaYZR7YYm6_4mNlPPqAGgteA5yboB", "1vyTGlo54egkaaBUx-uOP844DyFM5yRub"),
        CoreBtrBlock("neuro", "Neurology", "Integrated Neuro", "Sensory receptors, Movement Disorders, Headaches, CSF profiles, Stroke", Color(0xFF884EA0), "1uM7-llra5iHC-AeZqbgshNRbxabX-pMJ", "1FTjTJwsOazKZbgGvKYLD8_naXSoDtdjI"),
        CoreBtrBlock("renal", "Renal & Electrolytes", "Nephrology", "Tubular Acidosis, Glomerular Diseases, AKI/CKD, ABG & Electrolyte Protocols", Color(0xFF1A5276), "1jR6Gn9PtCY0-jNXTbU3kONmDn4QR21Kg", "1syrkWJp1gsO8EAcANa7VaCGu8CQat5d_"),
        CoreBtrBlock("resp", "Respiratory System", "Pulmonology", "Spirometry, Hypoxia, ARDS Criteria, Asthma/COPD Protocols, Lung Ca", Color(0xFF117A65), "1EtsM3wlny02fmSxoZtzXetCLQu98za8h", "13cs06LFY1_hZ7iPI8zW2oj7H2TBc9mLH"),
        CoreBtrBlock("endo", "Endocrine System", "Endocrine & Diabetes", "G-Protein pathways, DM Therapy, DKA vs HHS, Thyroid & Adrenal Crises", Color(0xFFD35400), "1nLiDJnMHcS8aXSSycdZzpYUy-snOJ9fy", "1xSTEhi2WBVB2lYwlU0zpS8X4htWaDXbg"),
        CoreBtrBlock("heme", "Hematology", "Blood & Oncology", "Flow Cytometry, Anemias, Leukemias, Lymphomas, Bleeding Disorders", Color(0xFF922B21), "1Ham3UZezQGH83otI0wxYj2aIC6n9X086", "1UT6m4PVoF-hNCrH3__uk0g7Zk9lq-hiB"),
        CoreBtrBlock("immuno", "Immunology", "Immune Mechanics", "Extravasation, Hypersensitivities, Primary Immunodeficiencies, Transplants", Color(0xFF1E8449), "1ct2G_tcgN30o0xQ6ucUkpMoVkpKxXdvf", "1HjUcwy7eqzosfuS_5saem2BTZO2pQwfn"),
        CoreBtrBlock("genphys", "General Physiology", "Fluid & Muscle Dynamics", "Darrow-Yannet diagrams, Nerve-Muscle Coupling, Exercise Physiology", Color(0xFF2471A3), "1fh550vwfASdtLjs-576idLCm4hh9e_jq", "1giMa3rFWamJ0q5pu2hN90DAyjcRPM6W-"),
        CoreBtrBlock("biochem", "Biochemistry", "Metabolism & Genetics", "Inborn Errors of Metabolism, Storage Disorders, Lipoproteins, Collagen", Color(0xFF148F77), "1zDesHXOuIK-hm0Uuefyqhfjmm3EHgNIS", ""),
        CoreBtrBlock("psm", "Preventive Medicine", "PSM & Biostatistics", "Prevention Levels, Study Designs, Screening Tests, Trial Phases, Biostats", Color(0xFF9A7D0A), "1QQ1NYtCVlTB2tgiJSCFzTqA9jpA9Xhok", ""),
        CoreBtrBlock("fmt", "Forensic Medicine", "FMT & Jurisprudence", "Injury Age, Asphyxia, Ballistics, Thanatology, BNSS/BSA Laws", Color(0xFF5D7A96), "", "1fBk37z_EDq2VIsroLBH4sB48kQOY3wXh"),
        CoreBtrBlock("obg", "Obstetrics & Gynaecology", "OBG", "Pelvic Prolapse, Semen Analysis, Amenorrhea/DSD, FIGO Fibroids, PCOS", Color(0xFF7D3C98), "1nKMODvfI_pt5qUC5GBQ8n8IcLDH1pFup", ""),
        CoreBtrBlock("peds", "Pediatrics", "Neonatology & Growth", "Sepsis Screen, Neonatal Jaundice, RDS/HMD, Tanner Stages, SAM Management", Color(0xFFD4AC0D), "1-oCiVqSS5R88GpIBefOmUsPRK_3IXZaT", ""),
        CoreBtrBlock("derm", "Dermatology", "Skin & Venereology", "Papulosquamous, STIs, Leprosy MDT, Vesicobullous, Drug Reactions", Color(0xFFA93226), "1ZJjAR1T4T2WO4vPXFRyj44wJqXf7J6e_", ""),
        CoreBtrBlock("rheum", "Rheumatology", "Autoimmunity & Joints", "Autoantibodies, Lupus Nephritis, Vasculitis Classification, Gout", Color(0xFF6C3483), "1WONhKfNts8M6CmBeSFAyLonoHbtaYl-y", ""),
        CoreBtrBlock("anat", "Anatomy", "Gross & Embryology", "Cranial Nerves, Pharyngeal Arches, Embryonic Shunts, Limb Nerves", Color(0xFFB03A2E), "1tN4bngfiX2M4AQGjDKawqIv4axysZoIj", "1jfAUy9jsFez6uik62EitEiicrSr2vCFF")
    )

    val COREBTR_SCHEDULE: List<CoreBtrScheduleWeek> = listOf(
        CoreBtrScheduleWeek("Week 1 (Days 1–7)", "Basic Sciences & Foundations", "General Physiology (D1–2) · Biochemistry & IEM (D3–4) · Immunology (D5–7)"),
        CoreBtrScheduleWeek("Week 2 (Days 8–14)", "Cardiovascular & Respiratory", "Integrated CVS & ECGs (D8–10) · Integrated Respiratory & Spirometry (D11–14)"),
        CoreBtrScheduleWeek("Week 3 (Days 15–21)", "Neurological & Renal Systems", "Integrative Neurology (D15–18) · Integrated Renal & Acid-Base (D19–21)"),
        CoreBtrScheduleWeek("Week 4 (Days 22–28)", "Endocrine, Hematology & Rheumatology", "Endocrine & DM (D22–24) · Hematology (D25–26) · Rheumatology (D27–28)"),
        CoreBtrScheduleWeek("Week 5 (Days 29–35)", "Clinical Specialties", "OBG (D29–31) · Pediatrics & Neonatology (D32–34) · Dermatology (D35)"),
        CoreBtrScheduleWeek("Week 6 (Days 36–42)", "PSM, FMT & Anatomy Consolidation", "PSM & Biostats (D36–38) · FMT & BNSS (D39–40) · Gross Anatomy (D41–42)")
    )

    val COREBTR_VIDEOS: List<CoreBtrVideo> = listOf(
        CoreBtrVideo("v_cvs_1", "Integrated CVS (Intro & Core)", "cvs", "Cardiovascular System", "1mQPJsw74O9wNWdj6UrmCNqL_-Nm8nGxh", "1.7 GB"),
        CoreBtrVideo("v_neuro_1", "Integrative Neurology", "neuro", "Neurology", "1Y_atfPrjNlB3cnzAFeMkblPeIvygLYCB", "1.7 GB"),
        CoreBtrVideo("v_renal_1", "Integrated Renal & Electrolytes", "renal", "Renal & Electrolytes", "1rttDJq6tvgDsE3V2jmXBq6VcItycXEba", "868 MB"),
        CoreBtrVideo("v_resp_1", "Integrated Respiratory System", "resp", "Respiratory System", "181mshotE4NZlZT6HTqbeCcKZvvBOijpn", "1.5 GB"),
        CoreBtrVideo("v_endo_1", "Integrated Endocrine System", "endo", "Endocrine System", "1Q-gailD2IYqb_hiPbqtc19s15IiK2MDj", "1.0 GB"),
        CoreBtrVideo("v_heme_1", "Hematology", "heme", "Hematology", "1MTTFGSjTfUEisZGVQRuM3WPhpQ7zTvoS", "1.5 GB"),
        CoreBtrVideo("v_immuno_1", "Immunology", "immuno", "Immunology", "1JIYWvU4pPjcH6fsEN9JQzL8V8G68Qs-0", "706 MB"),
        CoreBtrVideo("v_genphys_1", "General Physiology", "genphys", "General Physiology", "1q19C6FVhhF9SeLD2cZQAkTw-eEeKVNuU", "654 MB"),
        CoreBtrVideo("v_biochem_1", "Biochemistry — Part 1 of 2", "biochem", "Biochemistry", "1JFL1ANQgAMkXn5bH0vDzRhhCzm2L8wJM", "1.8 GB"),
        CoreBtrVideo("v_biochem_2", "Biochemistry — Part 2 of 2", "biochem", "Biochemistry", "1yb5yNtKI1yAXFS8qDGjW8vp7fj-9GguL", "170 MB"),
        CoreBtrVideo("v_psm_1", "Preventive & Social Medicine — Part 1 of 2", "psm", "Preventive Medicine", "1Dk1yZqoJb9A3RpDiTrsqe-lVsTVaGn5q", "1.8 GB"),
        CoreBtrVideo("v_psm_2", "Preventive & Social Medicine — Part 2 of 2", "psm", "Preventive Medicine", "1W_KUzMWVGHVYD9yInBa8tDPQl_3anQ0D", "1.2 GB"),
        CoreBtrVideo("v_fmt_1", "Forensic Medicine — Part 1 of 2", "fmt", "Forensic Medicine", "1usYLBiFr9-vsdxpPXb0QrT0KiYOoZE35", "1.8 GB"),
        CoreBtrVideo("v_fmt_2", "Forensic Medicine — Part 2 of 2", "fmt", "Forensic Medicine", "1IxcOwt5mz3XmHu04rNHBf1ulbBctaK8a", "62 MB"),
        CoreBtrVideo("v_obg_1", "Obstetrics & Gynaecology — Part 1 of 2", "obg", "Obstetrics & Gynaecology", "1aP_pgCONt7Kj9qNkpkpCz-upBuBcqBeY", "1.8 GB"),
        CoreBtrVideo("v_obg_2", "Obstetrics & Gynaecology — Part 2 of 2", "obg", "Obstetrics & Gynaecology", "1T-OhRPn3PlzGlzgJNliHrpHl3ptnPE3Y", "828 MB"),
        CoreBtrVideo("v_peds_1", "Pediatrics — Part 1", "peds", "Pediatrics", "1dVfyONVnj8cVugTYLU7eKb---7bL4zXS", "995 MB"),
        CoreBtrVideo("v_peds_2", "Pediatrics — Part 2", "peds", "Pediatrics", "1n2DYIguKJFwKsFvtyHXqk_cKbOka1_o2", "1.1 GB"),
        CoreBtrVideo("v_derm_1", "Dermatology", "derm", "Dermatology", "11n6L7C70KF8JrHYZZ3YEoRc56ZmOgCNX", "1.4 GB"),
        CoreBtrVideo("v_rheum_1", "Integrated Rheumatology", "rheum", "Rheumatology", "1DTV3ogh53_YDLIZiM4yOtceHb9qOvGLU", "501 MB"),
        CoreBtrVideo("v_anat_1", "Anatomy — Part 1 of 2", "anat", "Anatomy", "1rrSoO2R2vPZnR1uDWbsbza1yhwBeGITV", "1.8 GB"),
        CoreBtrVideo("v_anat_2", "Anatomy — Part 2 of 2", "anat", "Anatomy", "1Vc6iBzXdiohD7dNlbbAiMudrHPd6lGQd", "801 MB"),
        CoreBtrVideo("v_genpath_1", "General Pathology", "", "Pathology", "1TWaslfrjgoQ24BIah2MlUIjWce4C366I", "672 MB"),
        CoreBtrVideo("v_genpharm_1", "General Pharmacology", "", "Pharmacology", "1SchIAsNlWyrpPb0Ax4xQOdaGLYJ4ZrRL", "787 MB"),
        CoreBtrVideo("v_gihpb_1", "Integrated GI & HPB", "", "Medicine / Surgery", "1Y0VcMA1oCUefXU-QIeFe0w0avqY6qhUa", "705 MB"),
        CoreBtrVideo("v_micro_1", "Microbiology — Part 1 of 2", "", "Microbiology", "1BGj-JloNxvrWkIus2DlUy1iIq5Cebu6H", "1.8 GB"),
        CoreBtrVideo("v_micro_2", "Microbiology — Part 2 of 2", "", "Microbiology", "1gY3DoDaquTb0gVBtu-48IwZJN-5rvP--", "876 MB"),
        CoreBtrVideo("v_ent_1", "ENT — Part 1 of 2", "", "ENT", "1izH_cMZG2CthoL3VL5qM2xFC80ArSV0j", "1.8 GB"),
        CoreBtrVideo("v_ent_2", "ENT — Part 2 of 2", "", "ENT", "1vmxec6Cr57J_3nbNUHtxb-F6DaqeGYbJ", "339 MB"),
        CoreBtrVideo("v_ophtha_1", "Ophthalmology — Part 1 of 2", "", "Ophthalmology", "1qDEjiWla_G8UduK_ff0ISUh1zo7MPMqo", "1.8 GB"),
        CoreBtrVideo("v_ophtha_2", "Ophthalmology — Part 2 of 2", "", "Ophthalmology", "1j50vhgLktOzzbPIqmbaP3Z2JLDtXiRu3", "217 MB"),
        CoreBtrVideo("v_surg_1", "Surgery — Part 1 of 2", "", "Surgery", "1uxJ5h7NpzlqXIn5U2OR7ncyg8r8PW7UB", "1.8 GB"),
        CoreBtrVideo("v_surg_2", "Surgery — Part 2 of 2", "", "Surgery", "1jBPhTm0gmvzug_PKaXCb1-we7OPwIJEn", "994 MB"),
        CoreBtrVideo("v_ortho_1", "Orthopaedics — Part 1 of 2", "", "Orthopaedics", "13eP4sBke1A4CMj76AH4_EOCQXuvqPVqp", "1.8 GB"),
        CoreBtrVideo("v_psych_1", "Psychiatry", "", "Psychiatry", "1uQ2jRfn-ZrHgDEUySrvEd_nq_QN5OTf_", "1.2 GB"),
        CoreBtrVideo("v_radio_1", "Radiology", "", "Radiology", "1eKDLH-ks7wF0IoJiJ2q6l_mhbVvCZqG7", "1.7 GB"),
        CoreBtrVideo("v_anesth_1", "Anaesthesia", "", "Anaesthesia", "1rN51hyWU9hZPsIBMzN_fh0yvKPihnSGi", "1.2 GB")
    )

    val FREE_MEDICAL_REFS: List<FreeMedicalRef> = listOf(
        FreeMedicalRef("LITFL ECG Library", "Gold-standard ECG patterns, arrhythmias & clinical cases", "https://litfl.com/ecg-library/"),
        FreeMedicalRef("LITFL Top 100 ECGs", "Rapid high-yield ECG diagnostic quiz & pearls", "https://litfl.com/top-100-ecg/"),
        FreeMedicalRef("Radiopaedia", "Free peer-reviewed radiology cases & classic signs", "https://radiopaedia.org/"),
        FreeMedicalRef("DermNet NZ", "Clinical dermatology atlas & morphology guides", "https://dermnetnz.org/"),
        FreeMedicalRef("TeachMeAnatomy", "Structured gross anatomy & clinical correlates", "https://teachmeanatomy.info/"),
        FreeMedicalRef("NCBI StatPearls", "Open-access clinical medicine review articles", "https://www.ncbi.nlm.nih.gov/books/NBK430685/")
    )

    fun buildCoreBtrPdfList(): List<PdfDocumentItem> {
        val list = mutableListOf<PdfDocumentItem>()
        for (b in COREBTR_BLOCKS) {
            if (b.annotPdfDriveId.isNotBlank()) {
                list += PdfDocumentItem(
                    id = "cb_${b.id}_annot",
                    blockId = b.id,
                    variant = "annot",
                    title = "${b.title} — Annotated (Master Sheet)",
                    driveId = b.annotPdfDriveId,
                    downloadUrl = "https://drive.google.com/uc?export=download&id=${b.annotPdfDriveId}"
                )
            }
            if (b.blankPdfDriveId.isNotBlank()) {
                list += PdfDocumentItem(
                    id = "cb_${b.id}_blank",
                    blockId = b.id,
                    variant = "blank",
                    title = "${b.title} — Non-Annotated (Active Recall)",
                    driveId = b.blankPdfDriveId,
                    downloadUrl = "https://drive.google.com/uc?export=download&id=${b.blankPdfDriveId}"
                )
            }
        }
        return list
    }

    // High-yield clinical buzzwords & syndrome pairs for dynamic concept extraction & spider graph
    val CLINICAL_CONCEPTS: List<ClinicalConceptSeed> = listOf(
        ClinicalConceptSeed("nph", "Normal Pressure Hydrocephalus", "disease"),
        ClinicalConceptSeed("apml", "Acute Promyelocytic Leukemia", "disease"),
        ClinicalConceptSeed("hyperkalemia", "Hyperkalemia", "disease"),
        ClinicalConceptSeed("dka", "Diabetic Ketoacidosis", "disease"),
        ClinicalConceptSeed("hhs", "Hyperosmolar Hyperglycemic State", "disease"),
        ClinicalConceptSeed("sle", "Systemic Lupus Erythematosus", "disease"),
        ClinicalConceptSeed("marfan", "Marfan Syndrome", "disease"),
        ClinicalConceptSeed("wilson", "Wilson Disease", "disease"),
        ClinicalConceptSeed("myasthenia", "Myasthenia Gravis", "disease"),
        ClinicalConceptSeed("gbs", "Guillain-Barré Syndrome", "disease"),
        ClinicalConceptSeed("ms", "Multiple Sclerosis", "disease"),
        ClinicalConceptSeed("kawasaki", "Kawasaki Disease", "disease"),
        ClinicalConceptSeed("men1", "MEN-1 Syndrome", "disease"),
        ClinicalConceptSeed("pheo", "Pheochromocytoma", "disease"),
        ClinicalConceptSeed("addison", "Addison Disease", "disease"),
        ClinicalConceptSeed("cushing", "Cushing Syndrome", "disease"),
        ClinicalConceptSeed("ards", "ARDS", "disease"),
        ClinicalConceptSeed("ie", "Infective Endocarditis", "disease"),
        ClinicalConceptSeed("mi", "Myocardial Infarction", "disease"),
        ClinicalConceptSeed("rta", "Renal Tubular Acidosis", "disease"),
        ClinicalConceptSeed("auer_rods", "Auer Rods", "symptom"),
        ClinicalConceptSeed("peaked_t", "Peaked T Waves", "symptom"),
        ClinicalConceptSeed("magnetic_gait", "Magnetic Gait", "symptom"),
        ClinicalConceptSeed("kayser_fleischer", "Kayser-Fleischer Ring", "symptom"),
        ClinicalConceptSeed("malar_rash", "Malar Rash", "symptom"),
        ClinicalConceptSeed("ectopia_lentis", "Ectopia Lentis", "symptom"),
        ClinicalConceptSeed("ptosis", "Fluctuating Ptosis", "symptom"),
        ClinicalConceptSeed("areflexia", "Ascending Areflexia", "symptom"),
        ClinicalConceptSeed("strawberry_tongue", "Strawberry Tongue", "symptom"),
        ClinicalConceptSeed("osler_nodes", "Osler Nodes", "symptom"),
        ClinicalConceptSeed("st_elevation", "ST Elevation", "symptom"),
        ClinicalConceptSeed("anion_gap", "High Anion Gap Acidosis", "symptom"),
        ClinicalConceptSeed("hyperpigmentation", "Hyperkalemia & Pigmentation", "symptom"),
        ClinicalConceptSeed("hypertension", "Episodic Hypertension", "symptom"),
        ClinicalConceptSeed("optic_neuritis", "Optic Neuritis", "symptom"),
        ClinicalConceptSeed("nephrocalcinosis", "Nephrocalcinosis", "symptom")
    )

    // Default baseline syndrome connections so the Spider Graph is immediately educational even before imports
    val BASELINE_SYNDROME_EDGES: List<Pair<String, String>> = listOf(
        "nph" to "magnetic_gait",
        "apml" to "auer_rods",
        "hyperkalemia" to "peaked_t",
        "addison" to "hyperpigmentation",
        "addison" to "peaked_t",
        "dka" to "anion_gap",
        "dka" to "peaked_t",
        "rta" to "nephrocalcinosis",
        "sle" to "malar_rash",
        "sle" to "optic_neuritis",
        "ms" to "optic_neuritis",
        "wilson" to "kayser_fleischer",
        "marfan" to "ectopia_lentis",
        "myasthenia" to "ptosis",
        "gbs" to "areflexia",
        "kawasaki" to "strawberry_tongue",
        "ie" to "osler_nodes",
        "mi" to "st_elevation",
        "pheo" to "hypertension",
        "cushing" to "hypertension"
    )
}
