/**
 * MedAtlas Offline Parser Module (medatlas_parser.js)
 * Zero-dependency HTML QBank/PYQ streaming parser + 400 MB-safe .apkg (ZIP + SQLite3) parser
 * + Anti-bot sanitizer + Multi-institute / 19-subject path resolver + Dynamic concept miner.
 */
'use strict';

const SUBJECTS = [
      { id: 'anatomy', name: 'Anatomy', code: 'SUB-01', phase: 'Pre-Clinical', color: '#C0392B', dark: '#641E16' },
      { id: 'physiology', name: 'Physiology', code: 'SUB-02', phase: 'Pre-Clinical', color: '#1A5276', dark: '#0E2F44' },
      { id: 'biochemistry', name: 'Biochemistry', code: 'SUB-03', phase: 'Pre-Clinical', color: '#117A65', dark: '#0B4A3E' },
      { id: 'pathology', name: 'Pathology', code: 'SUB-04', phase: 'Para-Clinical', color: '#884EA0', dark: '#4A235A' },
      { id: 'pharmacology', name: 'Pharmacology', code: 'SUB-05', phase: 'Para-Clinical', color: '#D35400', dark: '#6E2C00' },
      { id: 'microbiology', name: 'Microbiology', code: 'SUB-06', phase: 'Para-Clinical', color: '#1E8449', dark: '#0E4D29' },
      { id: 'fmt', name: 'Forensic Medicine', code: 'SUB-07', phase: 'Para-Clinical', color: '#5D7A96', dark: '#2E4053' },
      { id: 'psm', name: 'PSM', code: 'SUB-08', phase: 'Para-Clinical', color: '#9A7D0A', dark: '#5B4A06' },
      { id: 'ent', name: 'ENT', code: 'SUB-09', phase: 'Clinical', color: '#2471A3', dark: '#154360' },
      { id: 'ophthalmology', name: 'Ophthalmology', code: 'SUB-10', phase: 'Clinical', color: '#148F77', dark: '#0B5345' },
      { id: 'medicine', name: 'Medicine', code: 'SUB-11', phase: 'Clinical', color: '#1A5276', dark: '#0E2F44' },
      { id: 'surgery', name: 'Surgery', code: 'SUB-12', phase: 'Clinical', color: '#B03A2E', dark: '#641E16' },
      { id: 'obg', name: 'Obstetrics & Gynaecology', code: 'SUB-13', phase: 'Clinical', color: '#7D3C98', dark: '#4A235A' },
      { id: 'paediatrics', name: 'Paediatrics', code: 'SUB-14', phase: 'Clinical', color: '#D4AC0D', dark: '#7D6608' },
      { id: 'orthopaedics', name: 'Orthopaedics', code: 'SUB-15', phase: 'Clinical', color: '#BA4A00', dark: '#6E2C00' },
      { id: 'dermatology', name: 'Dermatology', code: 'SUB-16', phase: 'Clinical', color: '#A93226', dark: '#641E16' },
      { id: 'psychiatry', name: 'Psychiatry', code: 'SUB-17', phase: 'Clinical', color: '#6C3483', dark: '#4A235A' },
      { id: 'radiology', name: 'Radiology', code: 'SUB-18', phase: 'Clinical', color: '#2E86C1', dark: '#1B4F72' },
      { id: 'anaesthesia', name: 'Anaesthesia', code: 'SUB-19', phase: 'Clinical', color: '#117A65', dark: '#0E4D3E' }
    ];

    const SUBJECT_BY_ID = Object.fromEntries(SUBJECTS.map(s => [s.id, s]));

    const SUBJECT_ALIASES = {
      'anatomy': 'anatomy', 'anat': 'anatomy',
      'physiology': 'physiology', 'physio': 'physiology',
      'biochemistry': 'biochemistry', 'biochem': 'biochemistry',
      'pathology': 'pathology', 'path': 'pathology', 'patho': 'pathology',
      'pharmacology': 'pharmacology', 'pharma': 'pharmacology', 'pharm': 'pharmacology',
      'microbiology': 'microbiology', 'micro': 'microbiology',
      'forensic medicine': 'fmt', 'forensic': 'fmt', 'fmt': 'fmt', 'forensic medicine and toxicology': 'fmt',
      'psm': 'psm', 'community medicine': 'psm', 'preventive and social medicine': 'psm', 'spm': 'psm',
      'ent': 'ent', 'otorhinolaryngology': 'ent', 'ear nose throat': 'ent',
      'ophthalmology': 'ophthalmology', 'opthalmology': 'ophthalmology', 'ophtha': 'ophthalmology', 'ophthal': 'ophthalmology', 'opthal': 'ophthalmology',
      'gynaecology': 'obg', 'gynecology': 'obg', 'obstetrics': 'obg', 'obgy': 'obg', 'obs & gyn': 'obg', 'obs and gyn': 'obg',
      'e.n.t': 'ent', 'e.n.t.': 'ent', 'ear nose and throat': 'ent', 'ear, nose & throat': 'ent',
      'skin & vd': 'dermatology', 'skin and vd': 'dermatology', 'venereology': 'dermatology',
      'anasthesia': 'anaesthesia', 'orthopedic': 'orthopaedics', 'orthopaedic': 'orthopaedics',
      'pediatric': 'paediatrics', 'paediatric': 'paediatrics', 'community med': 'psm', 'forensic med': 'fmt',
      'medicine': 'medicine', 'general medicine': 'medicine', 'internal medicine': 'medicine', 'med': 'medicine',
      'surgery': 'surgery', 'general surgery': 'surgery', 'surg': 'surgery',
      'obstetrics & gynaecology': 'obg', 'obstetrics & gynecology': 'obg', 'obstetrics and gynaecology': 'obg',
      'obstetrics and gynecology': 'obg', 'obg': 'obg', 'obgyn': 'obg', 'obs & gynae': 'obg', 'obs gynae': 'obg',
      'paediatrics': 'paediatrics', 'pediatrics': 'paediatrics', 'peds': 'paediatrics', 'paeds': 'paediatrics',
      'orthopaedics': 'orthopaedics', 'orthopedics': 'orthopaedics', 'ortho': 'orthopaedics',
      'dermatology': 'dermatology', 'derma': 'dermatology', 'derm': 'dermatology', 'skin': 'dermatology',
      'psychiatry': 'psychiatry', 'psych': 'psychiatry',
      'radiology': 'radiology', 'radio': 'radiology', 'radiodiagnosis': 'radiology',
      'anaesthesia': 'anaesthesia', 'anesthesia': 'anaesthesia', 'anaesthesiology': 'anaesthesia', 'anesthesiology': 'anaesthesia', 'anesth': 'anaesthesia'
    };

    const INSTITUTE_COLORS = {
      'Marrow': '#1A5276',
      'PrepLadder': '#117A65',
      'DAMS': '#C0392B',
      'DBMCI / Bhatia': '#884EA0',
      'Cerebellum': '#D35400',
      'BTR': '#9A7D0A',
      'First Aid': '#2471A3',
      'UWorld / Amboss': '#5D7A96',
      'Anki': '#6C3483',
      'Custom': '#4A5568'
    };

    function getInstituteColor(inst) {
      if (INSTITUTE_COLORS[inst]) return INSTITUTE_COLORS[inst];
      let h = 0;
      for (let i = 0; i < inst.length; i++) h = (h * 31 + inst.charCodeAt(i)) % 360;
      return `hsl(${h}, 48%, 36%)`;
    }

    /* =========================================================================
       2. ANTI-BOT SANITIZER & INSTITUTE / SUBJECT / VAULT DETECTION
       ========================================================================= */
    const ANTI_BOT_ZW_RE = /[\u00AD\u034F\u061C\u180E\u200B-\u200F\u202A-\u202E\u2060-\u206F\uFEFF]/g;
    const BOT_WATERMARK_RE = /(?:join\s+|shared\s+(?:by|via)\s+|downloaded\s+from\s+|telegram\s*:?\s*)?@[a-z0-9_]{3,}(?:bot|pg|neet|inicet|med|marrow|prep|dams|btr)[a-z0-9_]*\b|(?:https?:\/\/)?t\.me\/[a-z0-9_\/+-]+/gi;

    function cleanAntiBotText(raw) {
      if (raw == null) return '';
      let s = String(raw);
      // Remove invisible decoy spans often injected by Telegram scraper bots
      s = s.replace(/<span[^>]*style\s*=\s*["'][^"']*(?:display\s*:\s*none|font-size\s*:\s*0|opacity\s*:\s*0|visibility\s*:\s*hidden)[^"']*["'][^>]*>[\s\S]*?<\/span>/gi, '');
      s = s.replace(ANTI_BOT_ZW_RE, '');
      s = s.replace(/<br\s*\/?>/gi, '\n');
      s = s.replace(/<\/p>/gi, '\n');
      s = s.replace(/<[^>]+>/g, '');
      s = s.replace(/&nbsp;/gi, ' ').replace(/&amp;/gi, '&').replace(/&lt;/gi, '<').replace(/&gt;/gi, '>').replace(/&quot;/gi, '"').replace(/&#39;/gi, "'");
      s = s.replace(BOT_WATERMARK_RE, '');
      s = s.replace(/\[sound:[^\]]+\]/gi, '');
      s = s.replace(/[ \t]{2,}/g, ' ').replace(/\n{3,}/g, '\n\n').trim();
      return s;
    }

    function extractImageUrls(rawList, ...htmlSources) {
      const urls = [];
      const seen = new Set();
      const pushUrl = (u) => {
        if (!u) return;
        let s = String(u).replace(ANTI_BOT_ZW_RE, '').trim();
        if (!s || s === 'null' || s === 'undefined') return;
        // Accept http(s), data:image, or protocol-relative URLs
        if (s.startsWith('//')) s = 'https:' + s;
        if (!/^(?:https?:\/\/|data:image\/)/i.test(s)) return;
        if (!seen.has(s)) { seen.add(s); urls.push(s); }
      };
      const walk = (v) => {
        if (!v) return;
        if (typeof v === 'string') pushUrl(v);
        else if (Array.isArray(v)) v.forEach(walk);
        else if (typeof v === 'object') pushUrl(v.url || v.src || v.image || v.link || v.href);
      };
      walk(rawList);
      for (const h of htmlSources) {
        if (!h || typeof h !== 'string') continue;
        const cleanedH = h.replace(ANTI_BOT_ZW_RE, '');
        const imgRe = /<img[^>]+src\s*=\s*(?:"([^"]+)"|'([^']+)'|([^\s>]+))/gi;
        let m;
        while ((m = imgRe.exec(cleanedH)) !== null) pushUrl(m[1] || m[2] || m[3]);
        // Also capture plain external image URLs embedded in text/explanations
        const plainImgRe = /https?:\/\/[^\s"'<>]+\.(?:png|jpe?g|webp|gif|svg)(?:\?[^\s"'<>]*)?/gi;
        while ((m = plainImgRe.exec(cleanedH)) !== null) pushUrl(m[0]);
      }
      return urls;
    }

    function extractMediaUrls(rawList, ...htmlSources) {
      const urls = [];
      const seen = new Set();
      const pushUrl = (u) => {
        if (!u) return;
        let s = String(u).replace(ANTI_BOT_ZW_RE, '').trim();
        if (!s || s === 'null' || s === 'undefined') return;
        if (s.startsWith('//')) s = 'https:' + s;
        if (!/^https?:\/\//i.test(s)) return;
        if (/\.(?:png|jpe?g|webp|gif|svg)(?:\?|$)/i.test(s)) return;
        if (!seen.has(s)) { seen.add(s); urls.push(s); }
      };
      const walk = (v) => {
        if (!v) return;
        if (typeof v === 'string') pushUrl(v);
        else if (Array.isArray(v)) v.forEach(walk);
        else if (typeof v === 'object') pushUrl(v.url || v.src || v.link || v.href || v.video_url);
      };
      walk(rawList);
      for (const h of htmlSources) {
        if (!h || typeof h !== 'string') continue;
        const ch = h.replace(ANTI_BOT_ZW_RE, '');
        const tagRe = /<(?:video|source|iframe)[^>]+src\s*=\s*(?:"([^"]+)"|'([^']+)'|([^\s>]+))/gi;
        let m;
        while ((m = tagRe.exec(ch)) !== null) pushUrl(m[1] || m[2] || m[3]);
        const vidUrlRe = /https?:\/\/(?:(?:www\.)?(?:youtube\.com\/watch[^\s"'<>]+|youtu\.be\/[^\s"'<>]+|vimeo\.com\/[^\s"'<>]+|drive\.google\.com\/[^\s"'<>]+)|[^\s"'<>]+\.(?:mp4|webm|m3u8|mov|mp3|m4a)(?:\?[^\s"'<>]*)?)/gi;
        while ((m = vidUrlRe.exec(ch)) !== null) pushUrl(m[0]);
      }
      return urls;
    }

    function detectInstitute(filename, pathArr, sampleText) {
      const hay = `${filename || ''} ${(pathArr || []).join(' ')} ${(sampleText || '').slice(0, 600)}`.toLowerCase().replace(/[_-]+/g, ' ');
      if (/\bmarrow\b/.test(hay)) return 'Marrow';
      if (/\bprepladder\b|\bprep\s*ladder\b|\bprep_/.test(hay)) return 'PrepLadder';
      if (/\bdams\b/.test(hay)) return 'DAMS';
      if (/\bdbmci\b|\bbhatia\b|\begurukul\b/.test(hay)) return 'DBMCI / Bhatia';
      if (/\bcerebellum\b/.test(hay)) return 'Cerebellum';
      if (/\bbtr\b|\bzainab\b/.test(hay)) return 'BTR';
      if (/\bfirst\s*aid\b|\busmle\b/.test(hay)) return 'First Aid';
      if (/\buworld\b|\bamboss\b/.test(hay)) return 'UWorld / Amboss';
      if (/\.apkg$/i.test(filename || '')) return 'Anki';
      return 'Custom';
    }

    function extractPathSegments(parsed) {
      const segs = [];
      const pushVal = (v) => {
        if (!v) return;
        if (Array.isArray(v)) v.forEach(pushVal);
        else if (typeof v === 'string') {
          cleanAntiBotText(v).split(/[\/\\>|]|::/).forEach(part => {
            const t = part.trim();
            if (t) segs.push(t);
          });
        }
      };
      if (parsed && typeof parsed === 'object') {
        pushVal(parsed.path);
        pushVal(parsed.breadcrumbs);
        pushVal(parsed.folder);
        pushVal(parsed.category);
      }
      return segs;
    }

    function normalizeSubjectId(rawInput, fallbackFilename) {
      const candidates = [];
      const addCand = (v) => {
        if (!v) return;
        if (Array.isArray(v)) v.forEach(addCand);
        else candidates.push(String(v));
      };
      addCand(rawInput);
      addCand(fallbackFilename);

      const sortedKeys = Object.keys(SUBJECT_ALIASES).sort((a, b) => b.length - a.length);
      for (const cand of candidates) {
        if (!cand) continue;
        // Split any path-like candidate too, checking innermost segments first
        const parts = cleanAntiBotText(cand).split(/[\/\\>|]|::/).map(x => x.trim()).filter(Boolean).reverse();
        const toCheck = parts.length > 1 ? [...parts, cand] : [cand];
        for (const piece of toCheck) {
          let s = cleanAntiBotText(piece).toLowerCase()
            .replace(/\.html?$/i, '').replace(/\.apkg$/i, '').replace(/\.json$/i, '')
            .replace(/[_-]+/g, ' ')
            .replace(/\b(marrow|prepladder|prep|dams|dbmci|bhatia|cerebellum|btr|first\s*aid|uworld|amboss|anki|qb|qbank|pyq|pyqs|gt|swt|test|tests|mcqs?|notes?|deck|edition\s*\d+|ed\s*\d+|20\d\d|all|module|modules|subject|subjects|chapter|chapters)\b/g, ' ')
            .replace(/\s+/g, ' ').trim();
          if (!s) continue;
          if (SUBJECT_ALIASES[s]) return SUBJECT_ALIASES[s];
          for (const k of sortedKeys) {
            if (k.length >= 3 && new RegExp(`\\b${k.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\b`, 'i').test(s)) {
              return SUBJECT_ALIASES[k];
            }
          }
        }
      }
      return 'medicine'; // fallback only if no subject name appears anywhere
    }

    function detectVaultType(filename, pathArr, title) {
      const hay = `${filename || ''} ${(pathArr || []).join(' ')} ${title || ''}`.toLowerCase().replace(/[_-]+/g, ' ');
      if (/\b(pyq|pyqs|previous\s*year|aiims|ini[\s-]*cet|neet[\s-]*pg|fmge|jipmer|pgi)\b/.test(hay)) return 'pyq';
      if (/\b(gt|grand\s*test|swt|subject\s*wise\s*test|mock|mini\s*test|sim)\b/.test(hay)) return 'exam';
      return 'qbank';
    }

    function extractExamBadge(title, vault) {
      const t = cleanAntiBotText(title || '');
      const m = t.match(/\b(INI[\s-]*CET|AIIMS|NEET[\s-]*PG|NEET|FMGE|JIPMER|PGI|GT|SWT)\s*(?:[A-Za-z]+\s*)?(20\d\d|\d{1,3})\b/i);
      if (m) return `${m[1].toUpperCase().replace(/\s+/g, '-')} ${m[2]}`;
      if (vault === 'pyq') return 'PYQ';
      if (vault === 'exam') return 'EXAM';
      return '';
    }

    /* =========================================================================
       3. DYNAMIC CLINICAL CONCEPT MINER & SYNDROME CONNECTOR SPIDER GRAPH
          Zero hardcoded disease/concept lists! Mines medical phrases, markers,
          translocations, cloze targets, and symptom<->disease co-occurrences
          directly from the user's own uploaded HTMLs & .apkg decks.
       ========================================================================= */
    const CONCEPT_STOP_WORDS = new Set([
      'the','and','for','with','from','that','this','these','those','which','what','when','where','who','whom','whose',
      'patient','patients','male','female','year','years','old','presents','presented','presenting','history','clinical',
      'diagnosis','diagnosed','treatment','management','therapy','following','except','correct','incorrect','answer','option',
      'question','true','false','most','common','commonly','seen','associated','causes','cause','caused','feature','features',
      'finding','findings','normal','abnormal','increased','decreased','high','low','acute','chronic','primary','secondary',
      'severe','mild','moderate','early','late','first','second','third','stage','type','grade','class','group','level',
      'blood','serum','plasma','urine','tissue','cell','cells','body','bodies','organ','system','area','site','part',
      'case','cases','study','test','tests','sign','signs','symptom','symptoms','disease','diseases','syndrome','syndromes',
      'disorder','disorders','condition','conditions','lesion','lesions','mass','pain','fever','note','notes','pearl','explanation'
    ]);

    // Morphological & clinical head-noun patterns (grammar rules, NOT fixed diseases!)
    const PHRASE_HEAD_RE = /\b([A-Za-z][a-zA-Z0-9'’-]{2,}(?:[\s-][A-Za-z0-9'’-]{2,}){0,2})\s+(syndrome|disease|triad|pentad|sign|reflex|phenomenon|bodies|body|granules|rosettes|cells|smear|test|maneuver|fracture|palsy|neuropathy|carcinoma|sarcoma|lymphoma|leukemia|anemia|anaemia|vasculitis|nephritis|hepatitis|meningitis|cardiomyopathy|deficiency|toxicity|poisoning|chromosome|translocation|appearance|lesion|nodules|spots|patch|ring|spine|colon|heart|ulcer|diverticulum|stenosis|hernia)\b/gi;
    const GENETIC_MARKER_RE = /\bt\s*\(\s*\d{1,2}\s*;\s*\d{1,2}\s*\)|\b(?:HLA-[A-Z0-9]+|CD\d{1,3}[a-z]?|IL-\d{1,2}|Ig[GMAED]|MEN\s*[12][AB]?|BRCA[12]|BCR-ABL|PML-RARA|JAK2|BRAF|TP53|KRAS|EGFR|HER2|c-MYC|BCL-2|45,?XO|47,?XXY|trisomy\s+\d{1,2})\b/g;
    const MED_MORPH_RE = /\b([a-z]{4,}(?:itis|osis|oma|pathy|megaly|penia|philia|emia|aemia|uria|plasia|rrhea|rrhoea|scopy|graphy|statin|pril|sartan|olol|cillin|mycin|azole|mab|nib|vir|zole|dipine|prazole))\b/gi;

    // General clinical symptom/finding patterns for the Syndrome Connector Spider Graph
    const SYMPTOM_HEAD_RE = /\b(?:[a-z]{3,}\s+)?(?:triad|sign|reflex|rash|ptosis|miosis|anhidrosis|jaundice|hematuria|haematuria|hemoptysis|haemoptysis|diplopia|ataxia|chorea|dysphagia|pruritus|erythema|splenomegaly|hepatomegaly|lymphadenopathy|cyanosis|clubbing|murmur|edema|oedema|ascites|seizure|seizures|tremor|rigidity|hypocalcemia|hyperkalemia|hyponatremia|eosinophilia|thrombocytopenia|pancytopenia|proteinuria|oliguria|polyuria|photophobia|nystagmus|vertigo|tinnitus|stridor|wheezing|petechiae|purpura|vesicles|bullae|alopecia|hypoglycemia|hyperglycemia|acidosis|alkalosis|arrhythmia|bradycardia|tachycardia|hypotension|hypertension|hemolysis|haemolysis|steatorrhea|melena|hematemesis|epistaxis|amenorrhea|galactorrhea|hirsutism|gynecomastia|exophthalmos|papilledema|scotoma|hemiparesis|paraplegia|aphasia|dysarthria|hyperreflexia|hyporeflexia|fasciculations|myoclonus|dystonia|opisthotonus|trismus|keratitis|uveitis|conjunctivitis|arthralgia|arthritis|myalgia|synovitis|granuloma|cavitation|consolidation|effusion|pneumothorax|calcification|osteolysis|periosteal)\b/gi;

    const DISEASE_HEAD_SET = new Set([
      'syndrome','disease','carcinoma','sarcoma','lymphoma','leukemia','anemia','anaemia',
      'vasculitis','nephritis','hepatitis','meningitis','cardiomyopathy','deficiency',
      'toxicity','poisoning','palsy','neuropathy','fracture','diverticulum','stenosis','hernia'
    ]);

    function normalizeConceptKey(raw) {
      return raw.toLowerCase().replace(/['’]s\b/g, '').replace(/[^a-z0-9();-]+/g, ' ').replace(/\s+/g, ' ').trim();
    }

    function extractDynamicConceptsFromText(plainText, extraClozes) {
      if (!plainText || plainText.length < 10) return { concepts: [], diseases: [], symptoms: [] };
      const concepts = new Map(); // key -> displayLabel
      const diseases = new Map();
      const symptoms = new Map();

      const addTerm = (raw, targetMap) => {
        const clean = raw.replace(/\s+/g, ' ').trim();
        if (clean.length < 4 || clean.length > 48) return;
        const words = clean.toLowerCase().split(/\s+/);
        if (words.every(w => CONCEPT_STOP_WORDS.has(w))) return;
        if (words.length === 1 && (clean.length < 6 || CONCEPT_STOP_WORDS.has(words[0]))) return;
        // Reject phrases starting with generic filler words
        if (words.length > 1 && ['the','a','an','of','in','on','with','for','to','and','or','by','at','from','this','that','these','his','her','its','their','most','more','less','some','any','all','no','not','seen','show','shows','called','known','present','presents'].includes(words[0])) return;
        const key = normalizeConceptKey(clean);
        if (!key || key.length < 4 || CONCEPT_STOP_WORDS.has(key)) return;
        if (!targetMap.has(key)) targetMap.set(key, clean.charAt(0).toUpperCase() + clean.slice(1));
      };

      let m;
      PHRASE_HEAD_RE.lastIndex = 0;
      while ((m = PHRASE_HEAD_RE.exec(plainText)) !== null) {
        // Trim leading narrative words like "child with ", "patient of "
        const trimmedPrefix = m[1].replace(/^(?:.*\b(?:with|of|in|for|by|from|and|or|to|as|is|was|are|has|have|had|child|patient|man|woman|boy|girl|male|female|shows?|presents?|called|known)\s+)/i, '').trim();
        if (!trimmedPrefix) continue;
        const full = `${trimmedPrefix} ${m[2]}`.trim();
        const head = m[2].toLowerCase();
        addTerm(full, concepts);
        if (DISEASE_HEAD_SET.has(head)) addTerm(full, diseases);
        else addTerm(full, symptoms);
      }

      GENETIC_MARKER_RE.lastIndex = 0;
      while ((m = GENETIC_MARKER_RE.exec(plainText)) !== null) {
        addTerm(m[0].trim(), concepts);
        addTerm(m[0].trim(), symptoms);
      }

      MED_MORPH_RE.lastIndex = 0;
      while ((m = MED_MORPH_RE.exec(plainText)) !== null) {
        const tok = m[1].trim();
        addTerm(tok, concepts);
        if (/(?:itis|osis|oma|pathy|emia|aemia)$/i.test(tok) && !SYMPTOM_HEAD_RE.test(tok)) addTerm(tok, diseases);
        else if (/(?:megaly|penia|philia|uria|rrhea|rrhoea)$/i.test(tok)) addTerm(tok, symptoms);
      }

      SYMPTOM_HEAD_RE.lastIndex = 0;
      while ((m = SYMPTOM_HEAD_RE.exec(plainText)) !== null) {
        const sym = m[0].trim();
        const words = sym.toLowerCase().split(/\s+/);
        // Strip leading non-medical preposition/article
        const cleanedSym = (words.length > 1 && CONCEPT_STOP_WORDS.has(words[0])) ? words.slice(1).join(' ') : sym;
        if (cleanedSym.length >= 4 && !CONCEPT_STOP_WORDS.has(cleanedSym.toLowerCase())) {
          addTerm(cleanedSym, symptoms);
        }
      }

      if (Array.isArray(extraClozes)) {
        for (const cz of extraClozes) {
          if (cz && cz.length >= 4 && cz.length <= 42) addTerm(cz, concepts);
        }
      }

      return {
        concepts: [...concepts.entries()],
        diseases: [...diseases.entries()],
        symptoms: [...symptoms.entries()]
      };
    }

    /* =========================================================================
       4. PURE-JS OFFLINE .APKG (ZIP + RFC1951 INFLATE + SQLITE3 B-TREE) PARSER
       ========================================================================= */
    function inflateRawJS(src) {
      let pos = 0, bitBuf = 0, bitCnt = 0;
      function bits(n) {
        while (bitCnt < n) { bitBuf |= (src[pos++] || 0) << bitCnt; bitCnt += 8; }
        const v = bitBuf & ((1 << n) - 1);
        bitBuf >>>= n; bitCnt -= n;
        return v;
      }
      function buildTree(lengths) {
        let maxLen = 0;
        for (let i = 0; i < lengths.length; i++) if (lengths[i] > maxLen) maxLen = lengths[i];
        if (maxLen === 0) return { syms: [], counts: [], maxLen: 0 };
        const counts = new Int32Array(maxLen + 1);
        for (let i = 0; i < lengths.length; i++) counts[lengths[i]]++;
        counts[0] = 0;
        const offsets = new Int32Array(maxLen + 1);
        let total = 0;
        for (let i = 1; i <= maxLen; i++) { offsets[i] = total; total += counts[i]; }
        const syms = new Int32Array(total);
        for (let i = 0; i < lengths.length; i++) if (lengths[i] > 0) syms[offsets[lengths[i]]++] = i;
        return { syms, counts, maxLen };
      }
      function decodeSym(tree) {
        let code = 0, first = 0, idx = 0;
        for (let len = 1; len <= tree.maxLen; len++) {
          code |= bits(1);
          const count = tree.counts[len];
          if (code - count < first) return tree.syms[idx + (code - first)];
          idx += count; first = (first + count) << 1; code <<= 1;
        }
        throw new Error('Invalid DEFLATE Huffman code');
      }
      const fixedLit = new Uint8Array(288);
      for (let i = 0; i <= 143; i++) fixedLit[i] = 8;
      for (let i = 144; i <= 255; i++) fixedLit[i] = 9;
      for (let i = 256; i <= 279; i++) fixedLit[i] = 7;
      for (let i = 280; i <= 287; i++) fixedLit[i] = 8;
      const FIXED_LIT = buildTree(fixedLit);
      const FIXED_DIST = buildTree(new Uint8Array(32).fill(5));
      const LEN_BASE = [3,4,5,6,7,8,9,10,11,13,15,17,19,23,27,31,35,43,51,59,67,83,99,115,131,163,195,227,258];
      const LEN_EXTRA = [0,0,0,0,0,0,0,0,1,1,1,1,2,2,2,2,3,3,3,3,4,4,4,4,5,5,5,5,0];
      const DIST_BASE = [1,2,3,4,5,7,9,13,17,25,33,49,65,97,129,193,257,385,513,769,1025,1537,2049,3073,4097,6145,8193,12289,16385,24577];
      const DIST_EXTRA = [0,0,0,0,1,1,2,2,3,3,4,4,5,5,6,6,7,7,8,8,9,9,10,10,11,11,12,12,13,13];
      const CL_ORDER = [16,17,18,0,8,7,9,6,10,5,11,4,12,3,13,2,14,1,15];

      let out = new Uint8Array(Math.max(4096, src.length * 4));
      let outLen = 0;
      function ensure(n) {
        if (outLen + n <= out.length) return;
        let next = out.length * 2;
        while (next < outLen + n) next *= 2;
        const grown = new Uint8Array(next);
        grown.set(out.subarray(0, outLen));
        out = grown;
      }
      let bfinal = 0;
      while (!bfinal) {
        bfinal = bits(1);
        const btype = bits(2);
        if (btype === 0) {
          bitBuf = 0; bitCnt = 0;
          const len = src[pos] | (src[pos + 1] << 8);
          pos += 4;
          ensure(len);
          out.set(src.subarray(pos, pos + len), outLen);
          outLen += len; pos += len;
        } else if (btype === 1 || btype === 2) {
          let litTree = FIXED_LIT, distTree = FIXED_DIST;
          if (btype === 2) {
            const hlit = bits(5) + 257, hdist = bits(5) + 1, hclen = bits(4) + 4;
            const clLens = new Uint8Array(19);
            for (let i = 0; i < hclen; i++) clLens[CL_ORDER[i]] = bits(3);
            const clTree = buildTree(clLens);
            const lens = new Uint8Array(hlit + hdist);
            let i = 0;
            while (i < hlit + hdist) {
              const sym = decodeSym(clTree);
              if (sym < 16) lens[i++] = sym;
              else if (sym === 16) { const rep = bits(2) + 3, prev = lens[i - 1]; for (let k = 0; k < rep; k++) lens[i++] = prev; }
              else if (sym === 17) { i += bits(3) + 3; }
              else if (sym === 18) { i += bits(7) + 11; }
            }
            litTree = buildTree(lens.subarray(0, hlit));
            distTree = buildTree(lens.subarray(hlit));
          }
          while (true) {
            const sym = decodeSym(litTree);
            if (sym < 256) { ensure(1); out[outLen++] = sym; }
            else if (sym === 256) break;
            else {
              const lIdx = sym - 257;
              const length = LEN_BASE[lIdx] + (LEN_EXTRA[lIdx] ? bits(LEN_EXTRA[lIdx]) : 0);
              const dSym = decodeSym(distTree);
              const dist = DIST_BASE[dSym] + (DIST_EXTRA[dSym] ? bits(DIST_EXTRA[dSym]) : 0);
              ensure(length);
              for (let k = 0; k < length; k++) { out[outLen] = out[outLen - dist]; outLen++; }
            }
          }
        } else throw new Error('Invalid DEFLATE block type: ' + btype);
      }
      return out.subarray(0, outLen);
    }

    // Random-Access File.slice() ZIP reader: reads ONLY EOCD + Central Directory + target entry!
    // Handles 400 MB - 2 GB .apkg files on Android tablets using < 15 MB RAM (zero OOM crash).
    async function openSlicedZipArchive(file) {
      const size = file.size;
      const tailLen = Math.min(size, 65557);
      const tailBuf = new Uint8Array(await file.slice(size - tailLen, size).arrayBuffer());
      const tailView = new DataView(tailBuf.buffer, tailBuf.byteOffset, tailBuf.byteLength);

      let eocdPos = -1;
      for (let i = tailBuf.length - 22; i >= 0; i--) {
        if (tailView.getUint32(i, true) === 0x06054b50) { eocdPos = i; break; }
      }
      if (eocdPos < 0) throw new Error('Not a valid ZIP / .apkg archive.');

      let cdCount = tailView.getUint16(eocdPos + 10, true);
      let cdSize = tailView.getUint32(eocdPos + 12, true);
      let cdOffset = tailView.getUint32(eocdPos + 16, true);

      // ZIP64 fallback for huge archives
      if (cdOffset === 0xffffffff || cdCount === 0xffff) {
        const locPos = eocdPos - 20;
        if (locPos >= 0 && tailView.getUint32(locPos, true) === 0x07064b50) {
          const z64Off = Number(tailView.getBigUint64(locPos + 8, true));
          const z64Buf = new Uint8Array(await file.slice(z64Off, z64Off + 56).arrayBuffer());
          const z64View = new DataView(z64Buf.buffer);
          if (z64View.getUint32(0, true) === 0x06064b50) {
            cdCount = Number(z64View.getBigUint64(32, true));
            cdSize = Number(z64View.getBigUint64(40, true));
            cdOffset = Number(z64View.getBigUint64(48, true));
          }
        }
      }

      const cdBytes = new Uint8Array(await file.slice(cdOffset, cdOffset + cdSize).arrayBuffer());
      const cdView = new DataView(cdBytes.buffer, cdBytes.byteOffset, cdBytes.byteLength);
      const decoder = new TextDecoder('utf-8');
      const entries = {};
      let ptr = 0;
      for (let i = 0; i < cdCount && ptr + 46 <= cdBytes.length; i++) {
        if (cdView.getUint32(ptr, true) !== 0x02014b50) break;
        const method = cdView.getUint16(ptr + 10, true);
        let compSize = cdView.getUint32(ptr + 20, true);
        const nameLen = cdView.getUint16(ptr + 28, true);
        const extraLen = cdView.getUint16(ptr + 30, true);
        const commentLen = cdView.getUint16(ptr + 32, true);
        let localOffset = cdView.getUint32(ptr + 42, true);
        const name = decoder.decode(cdBytes.subarray(ptr + 46, ptr + 46 + nameLen));

        // Parse ZIP64 extra field if needed
        if (compSize === 0xffffffff || localOffset === 0xffffffff) {
          let exPtr = ptr + 46 + nameLen;
          const exEnd = exPtr + extraLen;
          while (exPtr + 4 <= exEnd) {
            const hdrId = cdView.getUint16(exPtr, true);
            const hdrSz = cdView.getUint16(exPtr + 2, true);
            if (hdrId === 0x0001) {
              let zp = exPtr + 4;
              if (cdView.getUint32(ptr + 24, true) === 0xffffffff) zp += 8;
              if (compSize === 0xffffffff) { compSize = Number(cdView.getBigUint64(zp, true)); zp += 8; }
              if (localOffset === 0xffffffff) { localOffset = Number(cdView.getBigUint64(zp, true)); }
              break;
            }
            exPtr += 4 + hdrSz;
          }
        }
        ptr += 46 + nameLen + extraLen + commentLen;
        entries[name] = { method, compSize, localOffset };
      }

      async function readEntry(name) {
        const e = entries[name];
        if (!e) return null;
        const hdrBuf = new Uint8Array(await file.slice(e.localOffset, e.localOffset + 30).arrayBuffer());
        const hdrView = new DataView(hdrBuf.buffer);
        const lNameLen = hdrView.getUint16(26, true);
        const lExtraLen = hdrView.getUint16(28, true);
        const dataStart = e.localOffset + 30 + lNameLen + lExtraLen;
        const raw = new Uint8Array(await file.slice(dataStart, dataStart + e.compSize).arrayBuffer());
        if (e.method === 0) return raw;
        if (e.method === 8) {
          if (typeof DecompressionStream !== 'undefined') {
            try {
              const ds = new DecompressionStream('deflate-raw');
              const writer = ds.writable.getWriter();
              writer.write(raw);
              writer.close();
              const chunks = [];
              const reader = ds.readable.getReader();
              while (true) {
                const { value, done } = await reader.read();
                if (done) break;
                chunks.push(value);
              }
              let total = 0; for (const c of chunks) total += c.length;
              const out = new Uint8Array(total);
              let off = 0; for (const c of chunks) { out.set(c, off); off += c.length; }
              return out;
            } catch (_) {}
          }
          return inflateRawJS(raw);
        }
        throw new Error('Unsupported ZIP compression method: ' + e.method);
      }
      return { names: Object.keys(entries), readEntry };
    }

    function createSqliteReader(buf) {
      const bytes = buf instanceof Uint8Array ? buf : new Uint8Array(buf);
      const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
      const td = new TextDecoder('utf-8');
      if (!td.decode(bytes.subarray(0, 16)).startsWith('SQLite format 3')) {
        throw new Error('Unrecognized Anki database format (if Zstd .anki21b, re-export with "Support older Anki versions" enabled).');
      }
      let pageSize = view.getUint16(16, false);
      if (pageSize === 1) pageSize = 65536;
      const usableSize = pageSize - bytes[20];
      function readVarint(arr, offset) {
        let val = 0;
        for (let i = 0; i < 9; i++) {
          const b = arr[offset + i];
          if (i === 8) return [val * 256 + b, offset + 9];
          val = val * 128 + (b & 0x7f);
          if ((b & 0x80) === 0) return [val, offset + i + 1];
        }
        return [val, offset + 9];
      }
      function readSignedInt(arr, off, len) {
        let v = (arr[off] & 0x80) ? -1 : 0;
        for (let i = 0; i < len; i++) v = v * 256 + arr[off + i];
        return v;
      }
      function readCellPayload(cellOffset, payloadSize) {
        const X = usableSize - 35;
        if (payloadSize <= X) return bytes.subarray(cellOffset, cellOffset + payloadSize);
        const M = ((usableSize - 12) * 32 / 255 | 0) - 23;
        const K = M + ((payloadSize - M) % (usableSize - 4));
        const localSize = K <= X ? K : M;
        const out = new Uint8Array(payloadSize);
        out.set(bytes.subarray(cellOffset, cellOffset + localSize), 0);
        let written = localSize;
        let nextPage = view.getUint32(cellOffset + localSize, false);
        let hops = 0;
        while (nextPage !== 0 && written < payloadSize && hops++ < 600) {
          const pStart = (nextPage - 1) * pageSize;
          nextPage = view.getUint32(pStart, false);
          const take = Math.min(usableSize - 4, payloadSize - written);
          out.set(bytes.subarray(pStart + 4, pStart + 4 + take), written);
          written += take;
        }
        return out;
      }
      function decodeRecord(payload) {
        let [hdrSize, ptr] = readVarint(payload, 0);
        const serialTypes = [];
        while (ptr < hdrSize) { let st; [st, ptr] = readVarint(payload, ptr); serialTypes.push(st); }
        let dPtr = hdrSize;
        const cols = [];
        for (const st of serialTypes) {
          if (st === 0) cols.push(null);
          else if (st === 1) { cols.push(readSignedInt(payload, dPtr, 1)); dPtr += 1; }
          else if (st === 2) { cols.push(readSignedInt(payload, dPtr, 2)); dPtr += 2; }
          else if (st === 3) { cols.push(readSignedInt(payload, dPtr, 3)); dPtr += 3; }
          else if (st === 4) { cols.push(readSignedInt(payload, dPtr, 4)); dPtr += 4; }
          else if (st === 5) { cols.push(readSignedInt(payload, dPtr, 6)); dPtr += 6; }
          else if (st === 6) { cols.push(readSignedInt(payload, dPtr, 8)); dPtr += 8; }
          else if (st === 7) { cols.push(new DataView(payload.buffer, payload.byteOffset + dPtr, 8).getFloat64(0, false)); dPtr += 8; }
          else if (st === 8) cols.push(0);
          else if (st === 9) cols.push(1);
          else if (st >= 12 && st % 2 === 0) { const len = (st - 12) / 2; cols.push(payload.subarray(dPtr, dPtr + len)); dPtr += len; }
          else if (st >= 13 && st % 2 === 1) { const len = (st - 13) / 2; cols.push(td.decode(payload.subarray(dPtr, dPtr + len))); dPtr += len; }
          else cols.push(null);
        }
        return cols;
      }
      function readTable(rootPage) {
        const rows = [];
        function walk(pageNum) {
          const pStart = (pageNum - 1) * pageSize;
          const hdrOff = pageNum === 1 ? 100 : 0;
          const pageType = bytes[pStart + hdrOff];
          const cellCount = view.getUint16(pStart + hdrOff + 3, false);
          if (pageType === 0x0d) {
            const ptrArrayStart = pStart + hdrOff + 8;
            for (let i = 0; i < cellCount; i++) {
              const cellRel = view.getUint16(ptrArrayStart + i * 2, false);
              let ptr = pStart + cellRel, payloadSize, rowid;
              [payloadSize, ptr] = readVarint(bytes, ptr);
              [rowid, ptr] = readVarint(bytes, ptr);
              const cols = decodeRecord(readCellPayload(ptr, payloadSize));
              cols._rowid = rowid;
              rows.push(cols);
            }
          } else if (pageType === 0x05) {
            const rightMost = view.getUint32(pStart + hdrOff + 8, false);
            const ptrArrayStart = pStart + hdrOff + 12;
            for (let i = 0; i < cellCount; i++) {
              const cellRel = view.getUint16(ptrArrayStart + i * 2, false);
              walk(view.getUint32(pStart + cellRel, false));
            }
            walk(rightMost);
          }
        }
        walk(rootPage);
        return rows;
      }
      const master = {};
      for (const r of readTable(1)) if (r[0] === 'table' && r[1] && r[3]) master[r[1]] = { rootPage: r[3], sql: r[4] || '' };
      return { master, readTable };
    }

    async function parseApkgFile(file, overrides, onProgress) {
      onProgress && onProgress(10, `Opening ${Math.round((file.size || 0) / 1048576)} MB .apkg via low-RAM stream…`);
      const zip = await openSlicedZipArchive(file);
      let dbBytes = await zip.readEntry('collection.anki21');
      if (!dbBytes) dbBytes = await zip.readEntry('collection.anki2');
      if (!dbBytes) {
        if (zip.names.includes('collection.anki21b')) {
          throw new Error('This .apkg uses Zstd (.anki21b). In Anki, export again with "Support older Anki versions" checked.');
        }
        throw new Error('No collection.anki21 or collection.anki2 database found inside .apkg.');
      }
      onProgress && onProgress(50, 'Reading SQLite3 notes & decks…');
      const db = createSqliteReader(dbBytes);
      if (!db.master.notes) throw new Error('SQLite database is missing the notes table.');

      const decksMap = {};
      if (db.master.col) {
        const colRows = db.readTable(db.master.col.rootPage);
        if (colRows.length && colRows[0][10]) {
          try {
            const dObj = JSON.parse(colRows[0][10]);
            for (const [k, v] of Object.entries(dObj)) decksMap[String(k)] = v.name || 'Default';
          } catch (_) {}
        }
      }
      const noteToDeck = {};
      if (db.master.cards) {
        for (const cr of db.readTable(db.master.cards.rootPage)) {
          const nid = String(cr[1] || '');
          const did = String(cr[2] || '');
          if (nid && decksMap[did]) noteToDeck[nid] = decksMap[did];
        }
      }

      // Read optional Anki media index {"0": "image.jpg", ...}
      const mediaFileToKey = {};
      const mediaDataCache = {};
      try {
        const mediaBytes = await zip.readEntry('media');
        if (mediaBytes) {
          const mediaJson = JSON.parse(new TextDecoder('utf-8').decode(mediaBytes));
          for (const [k, fname] of Object.entries(mediaJson)) mediaFileToKey[fname] = k;
        }
      } catch (_) {}

      const bytesToBase64 = (u8) => {
        let bin = '';
        const step = 0x8000;
        for (let i = 0; i < u8.length; i += step) {
          bin += String.fromCharCode.apply(null, u8.subarray(i, i + step));
        }
        return btoa(bin);
      };

      const isLargeApkg = (file.size || 0) > 25 * 1024 * 1024;
      let inlinedMediaCount = 0;
      const MAX_INLINED_MEDIA = isLargeApkg ? 120 : 600;
      const MAX_MEDIA_BYTES = isLargeApkg ? 180000 : 1200000;

      const resolveAnkiImgs = async (rawHtml) => {
        const urls = extractImageUrls(null, rawHtml);
        if (inlinedMediaCount >= MAX_INLINED_MEDIA) return urls;
        const imgRe = /<img[^>]+src\s*=\s*(?:"([^"]+)"|'([^']+)'|([^\s>]+))/gi;
        let m;
        while ((m = imgRe.exec(rawHtml || '')) !== null) {
          const src = (m[1] || m[2] || m[3] || '').trim();
          if (!src || /^(?:https?:|data:)/i.test(src)) continue;
          const zKey = mediaFileToKey[src];
          if (zKey !== undefined) {
            if (!mediaDataCache[zKey] && inlinedMediaCount < MAX_INLINED_MEDIA) {
              try {
                const mb = await zip.readEntry(zKey);
                if (mb && mb.length > 0 && mb.length <= MAX_MEDIA_BYTES) {
                  const ext = (src.split('.').pop() || 'png').toLowerCase();
                  const mime = ext === 'jpg' || ext === 'jpeg' ? 'image/jpeg' : ext === 'gif' ? 'image/gif' : ext === 'webp' ? 'image/webp' : ext === 'svg' ? 'image/svg+xml' : 'image/png';
                  mediaDataCache[zKey] = `data:${mime};base64,${bytesToBase64(mb)}`;
                  inlinedMediaCount++;
                }
              } catch (_) {}
            }
            if (mediaDataCache[zKey] && !urls.includes(mediaDataCache[zKey])) urls.push(mediaDataCache[zKey]);
          }
        }
        return urls;
      };

      onProgress && onProgress(75, 'Sanitizing anti-bot watermarks & indexing cards…');
      const noteRows = db.readTable(db.master.notes.rootPage);
      const cards = [];
      const fallbackDeck = file.name.replace(/\.apkg$/i, '');
      const inst = overrides.institute !== 'auto' ? overrides.institute : 'Anki';

      for (let i = 0; i < noteRows.length; i++) {
        if (i > 0 && i % 400 === 0) {
          onProgress && onProgress(Math.min(96, 75 + Math.round((i / noteRows.length) * 20)), `Indexed ${i.toLocaleString()} / ${noteRows.length.toLocaleString()} cards…`);
          await new Promise(r => setTimeout(r, 0));
        }
        const nr = noteRows[i];
        const nid = String(nr[0] ?? nr._rowid ?? i);
        const tagsRaw = cleanAntiBotText(nr[5] || '');
        const fldsRaw = String(nr[6] || '').split('\x1f');
        const rawFront = fldsRaw[0] || '';
        const rawBack = fldsRaw.slice(1).join('\n\n');
        const front = cleanAntiBotText(rawFront);
        const backParts = fldsRaw.slice(1).map(cleanAntiBotText).filter(Boolean);
        const back = backParts.join('\n\n') || (front.includes('{{c') ? 'Tap Cloze blanks above to reveal.' : '');
        const frontImages = await resolveAnkiImgs(rawFront);
        const backImages = await resolveAnkiImgs(rawBack);
        if (!front && frontImages.length === 0) continue;
        const deckName = cleanAntiBotText(noteToDeck[nid] || fallbackDeck) || fallbackDeck;
        const subjectId = overrides.subject !== 'auto'
          ? overrides.subject
          : normalizeSubjectId(`${deckName} ${tagsRaw}`, file.name);
        cards.push({
          id: `apkg_${Date.now()}_${i}_${Math.random().toString(36).slice(2, 6)}`,
          front: front || '[Image Card]',
          back,
          frontImages,
          backImages,
          deck: deckName,
          subjectId,
          institute: inst,
          tags: tagsRaw.split(/\s+/).filter(Boolean),
          isCloze: /\{\{c\d+::/i.test(front)
        });
      }
      onProgress && onProgress(100, `Extracted ${cards.length} flashcards.`);
      return cards;
    }

    /* =========================================================================
       5. STREAMING MULTI-FORMAT HTML / JSON / TSV PARSER (ANTI-BOT SAFE)
       ========================================================================= */
    function safeParseJsonObject(rawObjStr) {
      try { return JSON.parse(rawObjStr); } catch (_) {
        const cleaned = rawObjStr.replace(ANTI_BOT_ZW_RE, '').replace(/,\s*([}\]])/g, '$1');
        try { return JSON.parse(cleaned); } catch (__) { return null; }
      }
    }

    function normalizeQuestionRecord(q, idx) {
      const rawStem = q.text || q.raw_text || q.question || q.stem || '';
      const stem = cleanAntiBotText(q.raw_text || q.text || q.question || q.stem || '');
      const questionImages = extractImageUrls(
        [q.question_images, q.images, q.image, q.q_images, q.stem_images],
        rawStem, q.text
      );
      if (!stem && questionImages.length === 0) return null;
      let opts = [];
      if (Array.isArray(q.options)) {
        opts = q.options.map((o, oi) => {
          const lbl = typeof o === 'object' && o.label ? cleanAntiBotText(o.label) : String.fromCharCode(65 + oi);
          const rawOpt = typeof o === 'object' ? (o.text || o.value || '') : String(o || '');
          const txt = cleanAntiBotText(rawOpt);
          const oImgs = typeof o === 'object' ? extractImageUrls([o.images, o.image, o.img], rawOpt) : extractImageUrls(null, rawOpt);
          const corr = typeof o === 'object' ? Boolean(o.correct || o.is_correct) : false;
          return { label: lbl, text: txt, images: oImgs, correct: corr };
        }).filter(o => o.text || (o.images && o.images.length));
      }
      if (opts.length < 2) return null;
      let ansIdx = opts.findIndex(o => o.correct);
      if (ansIdx < 0 && q.correct_answer != null) {
        const ca = cleanAntiBotText(String(q.correct_answer)).trim().toUpperCase();
        ansIdx = opts.findIndex((o, oi) => o.label.toUpperCase() === ca || String.fromCharCode(65 + oi) === ca || String(oi) === ca);
      }
      if (ansIdx < 0) ansIdx = 0;
      const rawExp = q.explanation || q.solution || q.rationale || '';
      const explanation = cleanAntiBotText(rawExp);
      const explanationImages = extractImageUrls(
        [q.explanation_images, q.exp_images, q.solution_images, q.answer_images],
        rawExp
      );
      const videoUrls = extractMediaUrls([q.video, q.video_url, q.video_link, q.videos, q.explanation_video], rawExp);
      const audioUrls = extractMediaUrls([q.audio, q.audio_url, q.audios]);
      return {
        id: String(q.id || `q_${idx}`),
        stem: stem || 'Identify the finding shown in the image below:',
        questionImages,
        options: opts.map((o, oi) => ({
          label: o.label || String.fromCharCode(65 + oi),
          text: o.text,
          images: o.images && o.images.length ? o.images : undefined
        })),
        answerIndex: ansIdx,
        explanation,
        explanationImages,
        videoUrls: videoUrls.length ? videoUrls : undefined,
        audioUrls: audioUrls.length ? audioUrls : undefined
      };
    }

    async function streamParseHtmlFile(file, overrides, onProgress) {
      const CHUNK_SIZE = 4 * 1024 * 1024; // 4 MB streaming slices (tablet memory safe)
      const totalSize = file.size;
      const chapters = [];
      let foundTestsList = false;
      let inArray = false;
      let carry = '';
      let sampleText = '';

      // Pass 1: Stream-scan for TESTS_LIST = [ ... ] (handles 100+ MB Marrow/PrepLadder/DAMS HTMLs)
      for (let offset = 0; offset < totalSize; offset += CHUNK_SIZE) {
        const slice = file.slice(offset, Math.min(offset + CHUNK_SIZE, totalSize));
        const text = await slice.text();
        if (offset === 0) sampleText = text.slice(0, 2000);
        let buf = carry + text;
        let pos = 0;

        if (!foundTestsList) {
          const m = buf.match(/(?:const|let|var|window\.)\s*(?:TESTS_LIST|QUIZ_DATA|QBANK_DATA)\s*=\s*\[/);
          if (m) {
            foundTestsList = true;
            inArray = true;
            pos = m.index + m[0].length;
          } else {
            carry = buf.slice(-128);
            onProgress && onProgress(Math.min(85, Math.round(((offset + CHUNK_SIZE) / totalSize) * 85)), 'Scanning HTML stream…');
            continue;
          }
        }

        if (inArray) {
          let depth = 0, inStr = false, esc = false, objStart = -1;
          for (let i = pos; i < buf.length; i++) {
            const ch = buf[i];
            if (inStr) {
              if (esc) { esc = false; continue; }
              if (ch === '\\') { esc = true; continue; }
              if (ch === '"') inStr = false;
              continue;
            }
            if (ch === '"') { inStr = true; continue; }
            if (ch === '{') {
              if (depth === 0) objStart = i;
              depth++;
            } else if (ch === '}') {
              depth--;
              if (depth === 0 && objStart >= 0) {
                const rawObj = buf.slice(objStart, i + 1);
                const parsed = safeParseJsonObject(rawObj);
                if (parsed && Array.isArray(parsed.questions) && parsed.questions.length > 0) {
                  const normQs = parsed.questions.map(normalizeQuestionRecord).filter(Boolean);
                  if (normQs.length > 0) {
                    const pathArr = extractPathSegments(parsed);
                    const title = cleanAntiBotText(parsed.title || parsed.name || file.name.replace(/\.html?$/i, ''));
                    const inst = overrides.institute !== 'auto'
                      ? overrides.institute
                      : detectInstitute(file.name, pathArr, title + ' ' + sampleText);
                    const subCandidates = [
                      parsed.subject,
                      parsed.subject_name,
                      ...[...pathArr].reverse(),
                      title
                    ].filter(Boolean);
                    const subId = overrides.subject !== 'auto'
                      ? overrides.subject
                      : normalizeSubjectId(subCandidates, file.name);
                    const vault = overrides.vault !== 'auto'
                      ? overrides.vault
                      : detectVaultType(file.name, pathArr, title);
                    chapters.push({
                      id: `ch_${Date.now()}_${chapters.length}_${Math.random().toString(36).slice(2, 6)}`,
                      sourceOrder: chapters.length,
                      title,
                      subjectId: subId,
                      institute: inst,
                      vault,
                      examBadge: extractExamBadge(title, vault),
                      questions: normQs
                    });
                  }
                }
                objStart = -1;
                pos = i + 1;
              }
            } else if (ch === ']' && depth === 0) {
              inArray = false;
              break;
            }
          }
          carry = inArray ? (objStart >= 0 ? buf.slice(objStart) : buf.slice(pos)) : '';
        }
        onProgress && onProgress(Math.min(92, Math.round(((offset + CHUNK_SIZE) / totalSize) * 90)), `Parsed ${chapters.length} chapters…`);
        if (!inArray && foundTestsList) break;
      }

      // Fallback Pass 2: Smaller individual subject HTMLs or custom DOM Q&A pages (< 15 MB)
      if (chapters.length === 0 && totalSize < 15 * 1024 * 1024) {
        onProgress && onProgress(60, 'Parsing generic HTML / JSON structure…');
        const fullText = await file.text();
        const fallback = parseGenericTextOrHtml(fullText, file.name, overrides);
        chapters.push(...fallback.chapters);
        return { chapters, cards: fallback.cards };
      }

      onProgress && onProgress(100, `Parsed ${chapters.length} chapters.`);
      return { chapters, cards: [] };
    }

    function parseGenericTextOrHtml(text, filename, overrides) {
      const chapters = [];
      const cards = [];
      const inst = overrides.institute !== 'auto' ? overrides.institute : detectInstitute(filename, [], text);
      const subId = overrides.subject !== 'auto' ? overrides.subject : normalizeSubjectId(filename, filename);
      const vault = overrides.vault !== 'auto' ? overrides.vault : detectVaultType(filename, [], text.slice(0, 500));
      const baseTitle = cleanAntiBotText(filename.replace(/\.(html?|json|tsv|csv|txt)$/i, '')) || 'Imported Module';

      // 1. Try direct JSON
      const trimmed = text.trim();
      if (trimmed.startsWith('{') || trimmed.startsWith('[')) {
        const parsed = safeParseJsonObject(trimmed);
        if (parsed) {
          const arr = Array.isArray(parsed) ? parsed : (Array.isArray(parsed.questions) ? parsed.questions : []);
          if (arr.length && arr[0] && (arr[0].questions || arr[0].stem || arr[0].text || arr[0].question)) {
            if (arr[0].questions) {
              arr.forEach((ch, ci) => {
                const normQs = (ch.questions || []).map(normalizeQuestionRecord).filter(Boolean);
                if (normQs.length) {
                  const t = cleanAntiBotText(ch.title || `${baseTitle} #${ci + 1}`);
                  chapters.push({
                    id: `ch_${Date.now()}_${ci}`,
                    sourceOrder: ci,
                    title: t,
                    subjectId: overrides.subject !== 'auto' ? overrides.subject : normalizeSubjectId([ch.subject, ...extractPathSegments(ch).reverse(), t].filter(Boolean), filename),
                    institute: inst,
                    vault: overrides.vault !== 'auto' ? overrides.vault : detectVaultType(filename, ch.path || [], t),
                    examBadge: extractExamBadge(t, vault),
                    questions: normQs
                  });
                }
              });
            } else {
              const normQs = arr.map(normalizeQuestionRecord).filter(Boolean);
              if (normQs.length) {
                chapters.push({
                  id: `ch_${Date.now()}_0`,
                  title: baseTitle,
                  subjectId: subId,
                  institute: inst,
                  vault,
                  examBadge: extractExamBadge(baseTitle, vault),
                  questions: normQs
                });
              }
            }
          }
        }
      }

      // 2. Try TSV / Tab-Separated Flashcards (Anki text export)
      if (chapters.length === 0 && /\.(tsv|txt|csv)$/i.test(filename) || (chapters.length === 0 && !/<html|<div|<p/i.test(trimmed) && trimmed.includes('\t'))) {
        const lines = trimmed.split(/\r?\n/);
        lines.forEach((line, idx) => {
          if (!line.trim() || line.startsWith('#')) return;
          const parts = line.split('\t');
          if (parts.length >= 2) {
            const front = cleanAntiBotText(parts[0]);
            const back = cleanAntiBotText(parts.slice(1).join('\n'));
            if (front && back) {
              cards.push({
                id: `tsv_${Date.now()}_${idx}`,
                front,
                back,
                deck: baseTitle,
                subjectId: subId,
                institute: inst === 'Custom' ? 'Anki' : inst,
                tags: [],
                isCloze: /\{\{c\d+::/i.test(front)
              });
            }
          }
        });
      }

      // 3. Try Generic HTML DOM scraping for numbered MCQs (Q1. ... A) ... B) ... Answer: B)
      if (chapters.length === 0 && cards.length === 0) {
        const plain = cleanAntiBotText(text);
        const blocks = plain.split(/(?=(?:^|\n)(?:Q\.?\s*\d+|Question\s*\d+|\d+[\.\)])\s+)/i).filter(b => b.trim().length > 25);
        const parsedQs = [];
        for (let i = 0; i < blocks.length; i++) {
          const blk = blocks[i].trim();
          const optMatch = blk.match(/(?:^|\n)\s*([A-D])[\)\.\:]\s+(.+)/gi);
          if (!optMatch || optMatch.length < 2) continue;
          const firstOptIdx = blk.search(/(?:^|\n)\s*A[\)\.\:]\s+/i);
          if (firstOptIdx < 5) continue;
          const stem = blk.slice(0, firstOptIdx).replace(/^(?:Q\.?\s*\d+|Question\s*\d+|\d+[\.\)])\s*/i, '').trim();
          const rest = blk.slice(firstOptIdx);
          const ansMatch = rest.match(/(?:Correct\s*)?Ans(?:wer)?\s*[:\-]\s*\(?([A-D])\)?/i);
          const expMatch = rest.match(/(?:Explanation|Solution|Rationale)\s*[:\-]\s*([\s\S]+)/i);
          const opts = [];
          const optRe = /(?:^|\n)\s*([A-D])[\)\.\:]\s+([^\n]+)/gi;
          let om;
          while ((om = optRe.exec(rest)) !== null && opts.length < 5) {
            opts.push({ label: om[1].toUpperCase(), text: om[2].trim() });
          }
          if (opts.length >= 2 && stem) {
            const ansIdx = ansMatch ? Math.max(0, opts.findIndex(o => o.label === ansMatch[1].toUpperCase())) : 0;
            parsedQs.push({
              id: `dom_${i}`,
              stem,
              options: opts,
              answerIndex: ansIdx,
              explanation: expMatch ? expMatch[1].trim() : ''
            });
          }
        }
        if (parsedQs.length > 0) {
          chapters.push({
            id: `ch_${Date.now()}_dom`,
            title: baseTitle,
            subjectId: subId,
            institute: inst,
            vault,
            examBadge: extractExamBadge(baseTitle, vault),
            questions: parsedQs
          });
        }
      }

      return { chapters, cards };
    }

// Universal export (ES module / CommonJS / Browser global)
const MedAtlasParser = {
  SUBJECTS,
  SUBJECT_ALIASES,
  cleanAntiBotText,
  extractImageUrls,
  extractMediaUrls,
  detectInstitute,
  detectVaultType,
  extractPathSegments,
  normalizeSubjectId,
  extractDynamicConceptsFromText,
  inflateRawJS,
  openSlicedZipArchive,
  createSqliteReader,
  parseApkgFile,
  safeParseJsonObject,
  normalizeQuestionRecord,
  streamParseHtmlFile,
  parseGenericTextOrHtml
};

if (typeof module !== 'undefined' && module.exports) {
  module.exports = MedAtlasParser;
} else if (typeof window !== 'undefined') {
  window.MedAtlasParser = MedAtlasParser;
}