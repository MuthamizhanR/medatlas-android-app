package com.medatlas.qbank

import com.medatlas.qbank.data.ImportersAndCrypto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ImporterParserTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesMarrowStyleHtmlWithCssStylesAntiBotChaptersImagesAndExplanationBullets() {
        val tinyPngB64 =
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=="
        val paddingCss = "body { font-family: sans-serif; color: #111; } ".repeat(40)
        val html = """
            <!doctype html>
            <html>
            <head>
                <title>Marrow Pharmacology INI-CET PYQ 2024</title>
                <style>$paddingCss .correct { background: #dcfce7; }</style>
            </head>
            <body>
                <h2>Autonomic Nervous System</h2>
                <div class="question-card">
                    <div class="question-text">
                        Q1. A 58-year-old male on Amio&#8203;darone develops dry cough and reduced DLCO.
                        <span style="display:none">Join @MarrowQbankBot t.me/fake</span>
                        <span style="font-size:0px">hidden watermark</span>
                        <img src="data:image/png;base64,$tinyPngB64" />
                    </div>
                    <ul class="options">
                        <li class="option">A. Fast Na+ channel blockade</li>
                        <li class="option correct">B. Outward K+ channel (IKr) blockade</li>
                        <li class="option">C. Non-selective beta blockade</li>
                        <li class="option">D. L-type Ca2+ channel blockade</li>
                    </ul>
                    <details class="explanation">
                        <summary>Show Explanation</summary>
                        <p>Amiodarone causes pulmonary fibrosis with foamy alveolar macrophages.</p>
                        <ul>
                            <li>Baseline PFTs required</li>
                            <li>Corneal microdeposits are most common</li>
                        </ul>
                    </details>
                    <div class="pearl">Baseline PFTs and CXR are mandatory before starting Amiodarone.</div>
                </div>

                <h2>Cardiovascular Drugs</h2>
                <div class="question-card">
                    <div class="q-text">Q2. First-line cardiac membrane stabilizer in severe hyperkalemia with peaked T waves?</div>
                    <div class="opt" data-correct="false">Insulin + Dextrose</div>
                    <div class="opt" data-correct="false">Salbutamol nebulization</div>
                    <div class="opt" data-correct="true">IV Calcium Gluconate 10%</div>
                    <div class="opt" data-correct="false">Sodium polystyrene sulfonate</div>
                    <div class="solution">Calcium gluconate stabilizes myocardium within 1-3 minutes. Shared by @neetpg_bot</div>
                </div>
            </body>
            </html>
        """.trimIndent()

        val tempImgDir = File(System.getProperty("java.io.tmpdir"), "medatlas_test_imgs_${System.nanoTime()}")
        try {
            val res = ImportersAndCrypto.importFromText(
                title = "Marrow_Pharma_PYQ.html",
                rawText = html,
                imagesDir = tempImgDir
            )

            assertEquals("Marrow", res.module.institute)
            assertEquals("pharmacology", res.module.subjectId)
            assertEquals("pyq", res.module.vault)
            assertEquals(2, res.questions.size)

            val q1 = res.questions[0]
            assertEquals("Autonomic Nervous System", q1.chapterTitle)
            assertEquals(1, q1.correctIndex)
            assertTrue(q1.stem.contains("Amiodarone"))
            assertFalse(q1.stem.contains("MarrowQbankBot"))
            assertFalse(q1.stem.contains("hidden watermark"))
            assertFalse(q1.stem.contains("font-family"))
            val q1Opts = json.decodeFromString<List<String>>(q1.optionsJson)
            assertEquals(4, q1Opts.size)
            assertEquals("Outward K+ channel (IKr) blockade", q1Opts[1])
            assertTrue(q1.explanation.contains("foamy alveolar macrophages"))
            assertFalse(q1.explanation.contains("Show Explanation"))
            assertTrue(q1.clinicalPearl.contains("Baseline PFTs"))
            val q1Imgs = json.decodeFromString<List<String>>(q1.imageUrlsJson)
            assertEquals(1, q1Imgs.size)
            assertTrue(q1Imgs.first().startsWith("file://"))
            assertTrue(File(q1Imgs.first().removePrefix("file://")).exists())

            val q2 = res.questions[1]
            assertEquals("Cardiovascular Drugs", q2.chapterTitle)
            assertEquals(2, q2.correctIndex)
            assertFalse(q2.explanation.contains("@neetpg_bot"))
        } finally {
            tempImgDir.deleteRecursively()
        }
    }

    @Test
    fun parsesHtmlWithEmbeddedJsJsonContainingBracketSemicolonInExplanation() {
        val html = """
            <html><head><title>PrepLadder Pathology QBank</title></head>
            <body>
            <script>
                const qbankData = {
                    chapters: [
                        {
                            chapterTitle: "Hematology",
                            questions: [
                                {
                                    stem: "Auer rods and t(15;17) are pathognomonic for?",
                                    options: [
                                        { text: "CML", isCorrect: false },
                                        { text: "Acute Promyelocytic Leukemia (AML-M3)", isCorrect: true },
                                        { text: "ALL", isCorrect: false },
                                        { text: "CLL", isCorrect: false }
                                    ],
                                    explanation: "PML-RARA fusion [chr 15;17]; treat with ATRA + ATO."
                                }
                            ]
                        }
                    ]
                }
            </script>
            </body></html>
        """.trimIndent()

        val res = ImportersAndCrypto.importFromText("PrepLadder_Pathology.html", html)
        assertEquals("PrepLadder", res.module.institute)
        assertEquals("pathology", res.module.subjectId)
        assertEquals(1, res.questions.size)
        assertEquals("Hematology", res.questions[0].chapterTitle)
        assertEquals(1, res.questions[0].correctIndex)
        assertTrue(res.questions[0].explanation.contains("ATRA"))
    }

    @Test
    fun parsesFlatSiblingHtmlWithGreenInlineStyleAndNoCardWrapper() {
        val html = """
            <html><body>
                <p><b>Q1. Classic triad of Normal Pressure Hydrocephalus includes all EXCEPT:</b></p>
                <ol>
                    <li>Magnetic gait</li>
                    <li>Urinary incontinence</li>
                    <li>Dementia</li>
                    <li style="background-color: #dcfce7; color: #16a34a;">High CSF opening pressure</li>
                </ol>
                <p>Explanation: NPH presents with normal CSF opening pressure (Wet, Wobbly, Wacky).</p>
            </body></html>
        """.trimIndent()

        val res = ImportersAndCrypto.importFromText("Neuro_Notes.html", html)
        assertEquals(1, res.questions.size)
        assertEquals(3, res.questions[0].correctIndex)
        assertTrue(res.questions[0].explanation.contains("normal CSF opening pressure"))
    }

    @Test
    fun parsesFlatOptionJsonAndTextAnswer() {
        val rawJson = """
            [
                {
                    "question": "Kayser-Fleischer rings are seen in which disorder?",
                    "option_a": "Hemochromatosis",
                    "option_b": "Wilson Disease",
                    "option_c": "Menkes Disease",
                    "option_d": "Alkaptonuria",
                    "answer": "Wilson Disease",
                    "explanation": "ATP7B mutation on chromosome 13q."
                }
            ]
        """.trimIndent()

        val res = ImportersAndCrypto.importFromText("Biochemistry_Set.json", rawJson)
        assertEquals("biochemistry", res.module.subjectId)
        assertEquals(1, res.questions.size)
        assertEquals(1, res.questions[0].correctIndex)
    }

    @Test
    fun parsesPlaintextMcqsWithoutSplittingOnNumberedListsInsideExplanation() {
        val txt = """
            1. Which vitamin deficiency causes Wernicke encephalopathy?
            A) Vitamin B1 (Thiamine)
            B) Vitamin B6 (Pyridoxine)
            C) Vitamin B12 (Cobalamin)
            D) Vitamin C (Ascorbic acid)
            Correct Answer: A
            Explanation: Thiamine deficiency presents with a classic triad:
            1. Ophthalmoplegia
            2. Ataxia
            3. Confusion
            Pearl: Always give Thiamine BEFORE dextrose to avoid precipitating Wernicke encephalopathy.

            2. Which ECG finding is earliest in hyperkalemia?
            A) Widened QRS  B) Peaked T waves  C) Sine wave  D) U waves
            Ans: (B)
            Explanation: Tall tented peaked T waves appear first when serum K+ > 5.5 mEq/L.
        """.trimIndent()

        val res = ImportersAndCrypto.importFromText("DAMS_Medicine_GT1.txt", txt)
        assertEquals("DAMS", res.module.institute)
        assertEquals("medicine", res.module.subjectId)
        assertEquals("exam", res.module.vault)
        assertEquals(2, res.questions.size)

        val q1 = res.questions[0]
        assertEquals(0, q1.correctIndex)
        assertTrue(q1.explanation.contains("1. Ophthalmoplegia"))
        assertTrue(q1.explanation.contains("3. Confusion"))
        assertTrue(q1.clinicalPearl.contains("Thiamine BEFORE dextrose"))

        val q2 = res.questions[1]
        assertEquals(1, q2.correctIndex)
        val q2Opts = json.decodeFromString<List<String>>(q2.optionsJson)
        assertEquals(4, q2Opts.size)
        assertEquals("Peaked T waves", q2Opts[1])
    }

    @Test
    fun parsesCsvMcqsAndTsvFlashcards() {
        val csv = """
            Question,Option A,Option B,Option C,Option D,Answer,Explanation
            "Drug of choice for anaphylaxis?","Hydrocortisone","IM Epinephrine 1:1000","Chlorpheniramine","Dopamine","B","IM adrenaline in anterolateral thigh is first-line."
        """.trimIndent()

        val csvRes = ImportersAndCrypto.importFromText("Emergency_Pharma.csv", csv)
        assertEquals(1, csvRes.questions.size)
        assertEquals(1, csvRes.questions[0].correctIndex)

        val tsv = "Triad of NPH\tWet, Wobbly, Wacky\nKayser-Fleischer ring\tWilson Disease (ATP7B)"
        val tsvRes = ImportersAndCrypto.importFromText("HighYield_Cards.tsv", tsv)
        assertEquals(2, tsvRes.flashcards.size)
        assertEquals("Triad of NPH", tsvRes.flashcards[0].front)
    }

    @Test
    fun streamsMedAtlasTestsListMultiSubjectChaptersWithImagesAndTrailingCommas() {
        val html = """
            <!doctype html>
            <html>
            <head><title>Marrow Master Bank</title></head>
            <body>
            <script>
            const TESTS_LIST = [
              {
                "title": "Brachial Plexus",
                "path": ["Marrow", "Anatomy", "Upper Limb"],
                "questions": [
                  {
                    "id": "m1",
                    "raw_text": "Erb-Duchenne palsy involves which nerve roots? <span style='display:none'>@marrowbot</span>",
                    "question_images": ["https://cdn.example.com/erb.png"],
                    "options": [
                      { "label": "A", "text": "C5-C6", "correct": true },
                      { "label": "B", "text": "C8-T1", "correct": false },
                      { "label": "C", "text": "C3-C4", "correct": false },
                      { "label": "D", "text": "T1-T2", "correct": false },
                    ],
                    "explanation": "Upper trunk injury (C5-C6) produces waiter's tip deformity. See https://cdn.example.com/plexus.jpg",
                  }
                ]
              },
              {
                "title": "INI-CET 2024 Autonomic Drugs",
                "breadcrumbs": "PrepLadder > Pharmacology > PYQ",
                "questions": [
                  {
                    "id": "m2",
                    "text": "Drug of choice for organophosphate poisoning?",
                    "options": [
                      { "label": "A", "text": "Physostigmine" },
                      { "label": "B", "text": "Atropine" },
                      { "label": "C", "text": "Neostigmine" },
                      { "label": "D", "text": "Pilocarpine" }
                    ],
                    "correct_answer": "B",
                    "explanation": "Atropine reverses muscarinic toxicity; pralidoxime reactivates AChE.",
                    "explanation_images": [{ "url": "https://cdn.example.com/op_rx.webp" }]
                  }
                ]
              }
            ];
            </script>
            </body>
            </html>
        """.trimIndent()

        val res = ImportersAndCrypto.importFromText("Master_QBank.html", html)
        assertEquals(2, res.questions.size)

        val q1 = res.questions[0]
        assertEquals("anatomy", q1.subjectId)
        assertEquals("Marrow", q1.institute)
        assertEquals("qbank", q1.vault)
        assertEquals("Brachial Plexus", q1.chapterTitle)
        assertEquals(0, q1.correctIndex)
        assertFalse(q1.stem.contains("@marrowbot"))
        val q1Imgs = json.decodeFromString<List<String>>(q1.imageUrlsJson)
        val q1ExpImgs = json.decodeFromString<List<String>>(q1.explanationImagesJson)
        assertTrue(q1Imgs.contains("https://cdn.example.com/erb.png"))
        assertFalse(q1Imgs.contains("https://cdn.example.com/plexus.jpg"))
        assertTrue(q1ExpImgs.contains("https://cdn.example.com/plexus.jpg"))

        val q2 = res.questions[1]
        assertEquals("pharmacology", q2.subjectId)
        assertEquals("PrepLadder", q2.institute)
        assertEquals("pyq", q2.vault)
        assertEquals(1, q2.correctIndex)
        assertTrue(q1.chapterId < q2.chapterId) // Preserves exact sourceOrder
        val q2ExpImgs = json.decodeFromString<List<String>>(q2.explanationImagesJson)
        assertTrue(q2ExpImgs.contains("https://cdn.example.com/op_rx.webp"))
    }

    @Test
    fun resolvesSubjectAliasesAndDynamicClinicalConceptsFromMedAtlasParser() {
        assertEquals("ent", com.medatlas.qbank.data.StreamingHtmlParser.normalizeSubjectId(listOf("Marrow/E.N.T./Otology")))
        assertEquals("dermatology", com.medatlas.qbank.data.StreamingHtmlParser.normalizeSubjectId(listOf("Skin & VD Notes")))
        assertEquals("ophthalmology", com.medatlas.qbank.data.StreamingHtmlParser.normalizeSubjectId(listOf("Opthal_PYQ_2024.html")))
        assertEquals("obg", com.medatlas.qbank.data.StreamingHtmlParser.normalizeSubjectId(listOf("Marrow/Ed8/Obstetrics & Gynaecology/Labor")))
        assertEquals("anaesthesia", com.medatlas.qbank.data.StreamingHtmlParser.normalizeSubjectId(listOf("Anasthesia_GT.html")))
        assertEquals("fmt", com.medatlas.qbank.data.StreamingHtmlParser.normalizeSubjectId(listOf("Forensic Medicine and Toxicology")))

        val mined = com.medatlas.qbank.data.StreamingHtmlParser.extractDynamicConceptsFromText(
            "Patient with Marfan syndrome has ectopia lentis, PML-RARA t(15;17), HLA-B27 positivity, and massive splenomegaly."
        )
        val keys = mined.concepts.map { it.first }
        assertTrue(keys.any { it.contains("marfan syndrome") })
        assertTrue(keys.any { it.contains("pml-rara") })
        assertTrue(keys.any { it.contains("hla-b27") })
        assertTrue(keys.any { it.contains("splenomegaly") })
    }

    @Test
    fun normalizesDriveImagesAndRoundtripsEncryptedVault() {
        val html = """
            <html><body><script>
            const TESTS_LIST = [{
                "title": "CVS ECGs",
                "subject": "Medicine",
                "questions": [{
                    "text": "Identify this ECG finding.",
                    "question_images": ["https://drive.google.com/file/d/1mQPJsw74O9wNWdj6UrmCNqL_-Nm8nGxh/view"],
                    "options": [
                        {"label": "A", "text": "Atrial fibrillation", "correct": false},
                        {"label": "B", "text": "Hyperkalemia peaked T waves", "correct": true}
                    ],
                    "explanation": "Tall tented T waves indicate hyperkalemia."
                }]
            }];
            </script></body></html>
        """.trimIndent()
        val res = ImportersAndCrypto.importFromText("Marrow_CVS.html", html)
        assertEquals(1, res.questions.size)
        assertEquals(1, res.questions[0].correctIndex)
        assertTrue(res.questions[0].imageUrlsJson.contains("lh3.googleusercontent.com/d/1mQPJsw74O9wNWdj6UrmCNqL_-Nm8nGxh"))

        val backup = com.medatlas.qbank.data.EncryptedVaultBackup(
            exportedAt = 1700000000000L,
            modules = listOf(res.module),
            questions = res.questions,
            progress = emptyList(),
            flashcards = emptyList(),
            articles = emptyList(),
            videoNotes = emptyList(),
            customVideos = emptyList(),
            focusSessions = emptyList()
        )
        val encrypted = ImportersAndCrypto.encryptVault(backup, "medatlas2026")
        val decrypted = ImportersAndCrypto.decryptVault(encrypted, "medatlas2026")
        assertEquals(1, decrypted.questions.size)
        assertEquals("CVS ECGs", decrypted.questions[0].chapterTitle)
    }

    @Test
    fun streamsTurritSrcdocMultiChapterHtmlAndSkipsDummyCatchQuestions() {
        val turritHtml = """
            <!DOCTYPE html>
            <html>
            <body>
              <h1>Prep Rr Qb Physiology - Combined Tests</h1>
              <div id="test1" class="iframe-container" style="display:block;">
                <h2>CNS_Physiology</h2>
                <iframe srcdoc="&lt;!DOCTYPE html&gt;&lt;html&gt;&lt;body&gt;&lt;h2&gt;Instructions&lt;/h2&gt;&lt;script&gt;
                  let questions = [];
                  try {
                    questions = [{&quot;text&quot;: &quot;Nociceptors have their cell bodies located in which structure?&quot;, &quot;options&quot;: [{&quot;label&quot;: &quot;A&quot;, &quot;text&quot;: &quot;Dorsal root ganglion&quot;, &quot;correct&quot;: true}, {&quot;label&quot;: &quot;B&quot;, &quot;text&quot;: &quot;Ventral horn&quot;, &quot;correct&quot;: false}], &quot;correct_answer&quot;: &quot;A. Dorsal root ganglion&quot;, &quot;question_images&quot;: [&quot;https://cdn.example.com/q_drg.png&quot;], &quot;explanation_images&quot;: [&quot;https://cdn.example.com/exp_drg.png&quot;], &quot;audio&quot;: &quot;https://image.prepladder.com/content/test.mp3&quot;, &quot;explanation&quot;: &quot;&lt;p&gt;Ganong 26th Ed&lt;/p&gt;&quot;}];
                  } catch (error) {
                    questions = [{ text: &quot;What is 2 + 2?&quot;, options: [{ label: &quot;A&quot;, text: &quot;4&quot;, correct: true }, { label: &quot;B&quot;, text: &quot;5&quot;, correct: false }] }];
                  }
                &lt;/script&gt;&lt;/body&gt;&lt;/html&gt;"></iframe>
              </div>
              <div id="test2" class="iframe-container" style="display:none;">
                <h2>Cardiovascular_System_</h2>
                <iframe srcdoc="&lt;!DOCTYPE html&gt;&lt;html&gt;&lt;body&gt;&lt;script&gt;
                  let questions = [];
                  try {
                    questions = [{&quot;text&quot;: &quot;Which mechanism describes the Frank-Starling law?&quot;, &quot;options&quot;: [{&quot;label&quot;: &quot;A&quot;, &quot;text&quot;: &quot;Afterload reduction&quot;, &quot;correct&quot;: false}, {&quot;label&quot;: &quot;B&quot;, &quot;text&quot;: &quot;Preload-dependent stroke volume&quot;, &quot;correct&quot;: true}], &quot;correct_answer&quot;: &quot;B. Preload-dependent stroke volume&quot;, &quot;explanation&quot;: &quot;Increased venous return stretches sarcomeres.&quot;}];
                  } catch (error) {
                    questions = [{ text: &quot;What is 2 + 2?&quot;, options: [{ label: &quot;A&quot;, text: &quot;4&quot;, correct: true }, { label: &quot;B&quot;, text: &quot;5&quot;, correct: false }] }];
                  }
                &lt;/script&gt;&lt;/body&gt;&lt;/html&gt;"></iframe>
              </div>
            </body>
            </html>
        """.trimIndent()

        val res = ImportersAndCrypto.importFromText("Prep_RR_Qb_Physiology.html", turritHtml)
        assertEquals("PrepLadder", res.module.institute)
        assertEquals("physiology", res.module.subjectId)
        assertEquals(2, res.questions.size)
        assertEquals("CNS_Physiology", res.questions[0].chapterTitle)
        assertEquals(0, res.questions[0].correctIndex)
        assertTrue(res.questions[0].stem.contains("Nociceptors"))
        assertTrue(res.questions[0].imageUrlsJson.contains("q_drg.png"))
        assertFalse(res.questions[0].imageUrlsJson.contains("exp_drg.png"))
        assertTrue(res.questions[0].explanationImagesJson.contains("exp_drg.png"))
        assertTrue(res.questions[0].audioUrlsJson.contains("test.mp3"))
        assertEquals("Cardiovascular_System_", res.questions[1].chapterTitle)
        assertEquals(1, res.questions[1].correctIndex)
        assertTrue(res.questions[1].stem.contains("Frank-Starling"))
    }
}
