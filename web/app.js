(() => {
  'use strict';

  // ==================== Constants & Syllabus ====================

  const STORAGE_KEY = 'radiation_safety_quiz_progress_v1';

  const CATEGORIES = {
    public_image: {
      key: 'public_image',
      displayName: '公共题库 · 图片类试题',
      shortName: '公共图片题',
      weightDesc: '考卷占比 30%',
      color: '#D97706',
    },
    spec_basic: {
      key: 'spec_basic',
      displayName: '科研生产 · 辐射防护基础',
      shortName: '专业基础',
      weightDesc: '专业占比 60%（总卷 42%）',
      color: '#0E6B7E',
    },
    spec_law: {
      key: 'spec_law',
      displayName: '科研生产 · 辐射安全法规',
      shortName: '法律法规',
      weightDesc: '专业占比 40%（总卷 28%）',
      color: '#4F46E5',
    },
  };

  const CATEGORY_LIST = [CATEGORIES.public_image, CATEGORIES.spec_basic, CATEGORIES.spec_law];

  const TOPIC_DOMAINS = [
    { key: 'physics', label: '物理基础与生物效应', shortLabel: '物理与效应', color: '#0E6B7E' },
    { key: 'protection', label: '辐射防护与监测技术', shortLabel: '防护与监测', color: '#D97706' },
    { key: 'law', label: '法律法规与事故应急', shortLabel: '法规与应急', color: '#4F46E5' },
  ];

  const STANDARD_TOPICS = [
    { order: 1, name: '原子结构与核素', domain: 'physics' },
    { order: 2, name: '电离与非电离辐射', domain: 'physics' },
    { order: 3, name: '射线性质与相互作用', domain: 'physics' },
    { order: 4, name: '放射性衰变与半衰期', domain: 'physics' },
    { order: 5, name: '天然与人工辐射源', domain: 'physics' },
    { order: 6, name: '辐射量与单位', domain: 'physics' },
    { order: 7, name: '生物效应与辐射敏感性', domain: 'physics' },
    { order: 8, name: '辐射防护基本原则', domain: 'protection' },
    { order: 9, name: '剂量限值与工作场所分区', domain: 'protection' },
    { order: 10, name: '外照射防护与屏蔽', domain: 'protection' },
    { order: 11, name: '内照射防护与废物管理', domain: 'protection' },
    { order: 12, name: '辐射探测器原理与分类', domain: 'protection' },
    { order: 13, name: '仪器性能与监测仪表读数', domain: 'protection' },
    { order: 14, name: '场所、环境与流出物监测', domain: 'protection' },
    { order: 15, name: '个人剂量监测与管理', domain: 'protection' },
    { order: 16, name: '法规体系与监管职责', domain: 'law' },
    { order: 17, name: '放射源与射线装置分类', domain: 'law' },
    { order: 18, name: '辐射安全许可证与环评', domain: 'law' },
    { order: 19, name: '豁免管理与进出口转让', domain: 'law' },
    { order: 20, name: '辐射安全保卫与操作规范', domain: 'law' },
    { order: 21, name: '辐射事故分级与应急响应', domain: 'law' },
  ];

  const OFFICIAL_RATIOS = { publicPercent: 30, specBasicPercent: 42, specLawPercent: 28 };
  const RATIO_PRESETS = [
    { label: '官方 30/42/28', ratios: { publicPercent: 30, specBasicPercent: 42, specLawPercent: 28 } },
    { label: '均衡 34/33/33', ratios: { publicPercent: 34, specBasicPercent: 33, specLawPercent: 33 } },
    { label: '图片强化 50/30/20', ratios: { publicPercent: 50, specBasicPercent: 30, specLawPercent: 20 } },
    { label: '法规强化 20/30/50', ratios: { publicPercent: 20, specBasicPercent: 30, specLawPercent: 50 } },
    { label: '纯专业 0/60/40', ratios: { publicPercent: 0, specBasicPercent: 60, specLawPercent: 40 } },
  ];

  // ==================== Helpers ====================

  function esc(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function shuffle(arr) {
    const a = arr.slice();
    for (let i = a.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [a[i], a[j]] = [a[j], a[i]];
    }
    return a;
  }

  function formatSeconds(totalSec) {
    const safe = Math.max(0, Math.floor(totalSec || 0));
    const h = Math.floor(safe / 3600);
    const m = Math.floor((safe % 3600) / 60);
    const s = safe % 60;
    const pad = (n) => String(n).padStart(2, '0');
    return h > 0 ? `${h}:${pad(m)}:${pad(s)}` : `${pad(m)}:${pad(s)}`;
  }

  function formatDateTime(ms) {
    const d = new Date(ms);
    const pad = (n) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`;
  }

  function getImageSrc(fileName) {
    if (!fileName) return '';
    if (window.__INLINE_IMAGES__ && window.__INLINE_IMAGES__[fileName]) {
      const ext = fileName.toLowerCase().endsWith('.png') ? 'png' : 'jpeg';
      return `data:image/${ext};base64,${window.__INLINE_IMAGES__[fileName]}`;
    }
    return `./images/${fileName}`;
  }

  function isPortableMode() {
    return Boolean(window.__INLINE_QUESTIONS__);
  }

  function withPublicPercent(ratios, newPub) {
    const pub = Math.max(0, Math.min(100, Math.round(newPub)));
    const rem = 100 - pub;
    if (rem === 0) return { publicPercent: 100, specBasicPercent: 0, specLawPercent: 0 };
    const oldSpec = ratios.specBasicPercent + ratios.specLawPercent;
    const share = oldSpec > 0 ? ratios.specBasicPercent / oldSpec : 0.6;
    const basic = Math.max(0, Math.min(rem, Math.floor(rem * share)));
    return { publicPercent: pub, specBasicPercent: basic, specLawPercent: rem - basic };
  }

  function withSpecBasicPercent(ratios, newBasic) {
    const maxB = Math.max(0, 100 - ratios.publicPercent);
    const basic = Math.max(0, Math.min(maxB, Math.round(newBasic)));
    return { publicPercent: ratios.publicPercent, specBasicPercent: basic, specLawPercent: Math.max(0, maxB - basic) };
  }

  function withSpecLawPercent(ratios, newLaw) {
    const maxL = Math.max(0, 100 - ratios.publicPercent);
    const law = Math.max(0, Math.min(maxL, Math.round(newLaw)));
    return { publicPercent: ratios.publicPercent, specBasicPercent: Math.max(0, maxL - law), specLawPercent: law };
  }

  function ratiosEqual(a, b) {
    return a.publicPercent === b.publicPercent && a.specBasicPercent === b.specBasicPercent && a.specLawPercent === b.specLawPercent;
  }

  // ==================== Quiz Engine (100% parity with Kotlin/Swift) ====================

  const QuizEngine = {
    DISPLAY_LABELS: ['A', 'B', 'C', 'D', 'E', 'F', 'G', 'H'],

    displayLabelForIndex(idx) {
      return idx >= 0 && idx < this.DISPLAY_LABELS.length
        ? this.DISPLAY_LABELS[idx]
        : String.fromCharCode(65 + idx);
    },

    isTailAnchorOption(opt) {
      if (opt && opt.image && String(opt.image).trim()) return false;
      const trimmed = String(opt?.text || '').trim();
      return trimmed.startsWith('以上') || trimmed.startsWith('上述');
    },

    generateShuffledOptionOrder(q) {
      const originalLabels = (q.options || []).map((o) => o.label);
      if (originalLabels.length <= 1) return originalLabels;

      let splitIdx = q.options.length;
      while (splitIdx > 0 && this.isTailAnchorOption(q.options[splitIdx - 1])) {
        splitIdx--;
      }
      const shufflable = originalLabels.slice(0, splitIdx);
      const pinnedTail = originalLabels.slice(splitIdx);
      if (shufflable.length <= 1) return originalLabels;

      let shuffled = shuffle(shufflable);
      let attempts = 0;
      const sameAsOrig = (arr) => arr.every((v, i) => v === shufflable[i]);
      while (sameAsOrig(shuffled) && attempts < 8) {
        shuffled = shuffle(shufflable);
        attempts++;
      }
      if (sameAsOrig(shuffled)) {
        shuffled = [...shufflable.slice(1), shufflable[0]];
      }
      return [...shuffled, ...pinnedTail];
    },

    generateOptionOrders(questions) {
      const orders = {};
      for (const q of questions || []) {
        orders[q.id] = this.generateShuffledOptionOrder(q);
      }
      return orders;
    },

    resolveQuestionOptions(q, optionOrder = null) {
      const originalLabels = (q.options || []).map((o) => o.label);
      const byLabel = {};
      for (const o of q.options || []) byLabel[o.label] = o;

      const origSet = new Set(originalLabels);
      const validOrder = Array.isArray(optionOrder) &&
        optionOrder.length === originalLabels.length &&
        new Set(optionOrder).size === originalLabels.length &&
        optionOrder.every((l) => origSet.has(l));

      const effectiveOrder = validOrder ? optionOrder : originalLabels;
      const isShuffled = validOrder && effectiveOrder.some((l, i) => l !== originalLabels[i]);

      const originalToDisplay = {};
      const displayToOriginal = {};
      const options = effectiveOrder.map((origLabel, idx) => {
        const opt = byLabel[origLabel];
        const displayLabel = isShuffled ? this.displayLabelForIndex(idx) : opt.label;
        originalToDisplay[opt.label] = displayLabel;
        displayToOriginal[displayLabel] = opt.label;
        return {
          displayLabel,
          originalLabel: opt.label,
          text: opt.text || '',
          image: opt.image || null,
        };
      });

      return {
        options,
        isShuffled,
        originalToDisplay,
        displayToOriginal,
        formatLabelsForDisplay(origLabels) {
          const arr = Array.isArray(origLabels) ? origLabels : [...(origLabels || [])];
          return [...new Set(arr.map((l) => originalToDisplay[l] || l))].sort().join('、');
        },
        mappingSummary() {
          return options.map((o) => `${o.displayLabel}=原${o.originalLabel}`).join(' · ');
        },
      };
    },

    scoreQuestion(q, selectedSet) {
      const maxPts = q.type === 'multi' ? 4 : 2;
      if (!selectedSet || selectedSet.size === 0) {
        return { points: 0, maxPoints: maxPts, status: 'unanswered' };
      }
      const correctSet = new Set(q.answer);
      if (q.type !== 'multi') {
        const ok = selectedSet.size === correctSet.size && [...selectedSet].every((x) => correctSet.has(x));
        return { points: ok ? 2 : 0, maxPoints: 2, status: ok ? 'correct' : 'wrong' };
      }
      for (const x of selectedSet) {
        if (!correctSet.has(x)) return { points: 0, maxPoints: 4, status: 'wrong' };
      }
      if (selectedSet.size === correctSet.size) return { points: 4, maxPoints: 4, status: 'correct' };
      return { points: Math.min(selectedSet.size, 3), maxPoints: 4, status: 'partial' };
    },

    distributeCounts(total, ratios, caps) {
      const rawW = [
        Math.max(0, ratios.publicPercent),
        Math.max(0, ratios.specBasicPercent),
        Math.max(0, ratios.specLawPercent),
      ];
      const rawSum = rawW[0] + rawW[1] + rawW[2];
      const weights = rawSum > 0 ? rawW : [30, 42, 28];
      const weightSum = weights[0] + weights[1] + weights[2];
      const exact = weights.map((w) => (total * w) / weightSum);
      const counts = exact.map((e, i) => Math.min(Math.floor(e), caps[i]));
      const remainders = exact.map((e) => e - Math.floor(e));

      const totalCap = caps[0] + caps[1] + caps[2];
      let remaining = Math.min(total, totalCap) - (counts[0] + counts[1] + counts[2]);

      const remOrder = [0, 1, 2].sort((a, b) => remainders[b] - remainders[a]);
      for (const idx of remOrder) {
        if (remaining <= 0) break;
        if (weights[idx] > 0 && counts[idx] < caps[idx]) {
          counts[idx]++;
          remaining--;
        }
      }

      const wOrder = [0, 1, 2].sort((a, b) => weights[b] - weights[a]);
      while (remaining > 0) {
        let allocated = false;
        for (const idx of wOrder) {
          if (remaining <= 0) break;
          if (weights[idx] > 0 && counts[idx] < caps[idx]) {
            counts[idx]++;
            remaining--;
            allocated = true;
          }
        }
        if (!allocated) {
          for (let idx = 0; idx < 3; idx++) {
            if (remaining <= 0) break;
            if (counts[idx] < caps[idx]) {
              counts[idx]++;
              remaining--;
              allocated = true;
            }
          }
        }
        if (!allocated) break;
      }
      return counts;
    },

    computeWeightedPracticeCounts(deckSize, ratios = OFFICIAL_RATIOS, caps = [204, 297, 122]) {
      const totalCap = caps[0] + caps[1] + caps[2];
      if (totalCap <= 0) return [0, 0, 0];
      const safe = Math.max(1, Math.min(deckSize, totalCap));
      return this.distributeCounts(safe, ratios, caps);
    },

    computeExamQuota(config) {
      if (config.isFullBank) {
        return {
          publicSingle: 94, publicMulti: 110,
          specBasicSingle: 217, specBasicMulti: 80,
          specLawSingle: 68, specLawMulti: 54,
        };
      }
      const n = Math.max(10, Math.min(120, config.totalQuestions));
      const r = config.ratios;
      if (n === 50 && ratiosEqual(r, OFFICIAL_RATIOS)) {
        return { publicSingle: 12, publicMulti: 3, specBasicSingle: 17, specBasicMulti: 4, specLawSingle: 11, specLawMulti: 3 };
      }
      if (n === 100 && ratiosEqual(r, OFFICIAL_RATIOS)) {
        return { publicSingle: 24, publicMulti: 6, specBasicSingle: 34, specBasicMulti: 8, specLawSingle: 22, specLawMulti: 6 };
      }
      const maxSingles = [94, 217, 68];
      const maxMultis = [110, 80, 54];
      const caps = [204, 297, 122];
      const totals = this.distributeCounts(n, r, caps);
      const targetMulti = Math.round(n * 0.20);
      const multis = [0, 1, 2].map((i) => {
        const minM = Math.max(0, totals[i] - maxSingles[i]);
        const maxM = Math.min(totals[i], maxMultis[i]);
        return Math.max(minM, Math.min(maxM, Math.round(totals[i] * 0.20)));
      });
      let diff = targetMulti - (multis[0] + multis[1] + multis[2]);
      const byTot = [0, 1, 2].sort((a, b) => totals[b] - totals[a]);
      while (diff !== 0) {
        let changed = false;
        for (const i of byTot) {
          if (diff === 0) break;
          const minM = Math.max(0, totals[i] - maxSingles[i]);
          const maxM = Math.min(totals[i], maxMultis[i]);
          if (diff > 0 && multis[i] < maxM) { multis[i]++; diff--; changed = true; }
          else if (diff < 0 && multis[i] > minM) { multis[i]--; diff++; changed = true; }
        }
        if (!changed) break;
      }
      const singles = [0, 1, 2].map((i) => totals[i] - multis[i]);
      return {
        publicSingle: singles[0], publicMulti: multis[0],
        specBasicSingle: singles[1], specBasicMulti: multis[1],
        specLawSingle: singles[2], specLawMulti: multis[2],
      };
    },

    quotaSummary(q) {
      const publicTotal = q.publicSingle + q.publicMulti;
      const specBasicTotal = q.specBasicSingle + q.specBasicMulti;
      const specLawTotal = q.specLawSingle + q.specLawMulti;
      const singleTotal = q.publicSingle + q.specBasicSingle + q.specLawSingle;
      const multiTotal = q.publicMulti + q.specBasicMulti + q.specLawMulti;
      const totalQuestions = singleTotal + multiTotal;
      const maxScore = singleTotal * 2 + multiTotal * 4;
      return {
        ...q,
        publicTotal, specBasicTotal, specLawTotal,
        singleTotal, multiTotal, totalQuestions, maxScore,
        publicPoints: q.publicSingle * 2 + q.publicMulti * 4,
        specBasicPoints: q.specBasicSingle * 2 + q.specBasicMulti * 4,
        specLawPoints: q.specLawSingle * 2 + q.specLawMulti * 4,
      };
    },

    generateExamQuestions(allQuestions, config, wrongSet, masteredSet) {
      if (config.isFullBank) {
        const singles = allQuestions.filter((q) => q.type !== 'multi');
        const multis = allQuestions.filter((q) => q.type === 'multi');
        if (config.prioritizeWeakQuestions) {
          const orderWeak = (list) => [
            ...shuffle(list.filter((q) => wrongSet.has(q.id))),
            ...shuffle(list.filter((q) => !wrongSet.has(q.id) && !masteredSet.has(q.id))),
            ...shuffle(list.filter((q) => !wrongSet.has(q.id) && masteredSet.has(q.id))),
          ];
          return [...orderWeak(singles), ...orderWeak(multis)];
        }
        return [...shuffle(singles), ...shuffle(multis)];
      }
      const quota = this.computeExamQuota(config);
      const pick = (catKey, isMulti, count) => {
        const pool = allQuestions.filter((q) => q.category === catKey && (q.type === 'multi') === isMulti);
        if (pool.length <= count) return shuffle(pool);
        if (config.prioritizeWeakQuestions) {
          return [
            ...shuffle(pool.filter((q) => wrongSet.has(q.id))),
            ...shuffle(pool.filter((q) => !wrongSet.has(q.id) && !masteredSet.has(q.id))),
            ...shuffle(pool.filter((q) => !wrongSet.has(q.id) && masteredSet.has(q.id))),
          ].slice(0, count);
        }
        return shuffle(pool).slice(0, count);
      };
      const singles = shuffle([
        ...pick('public_image', false, quota.publicSingle),
        ...pick('spec_basic', false, quota.specBasicSingle),
        ...pick('spec_law', false, quota.specLawSingle),
      ]);
      const multis = shuffle([
        ...pick('public_image', true, quota.publicMulti),
        ...pick('spec_basic', true, quota.specBasicMulti),
        ...pick('spec_law', true, quota.specLawMulti),
      ]);
      return [...singles, ...multis];
    },

    generateWeightedPracticeDeck(allQuestions, deckSize, ratios, wrongSet, masteredSet) {
      if (!allQuestions.length) return [];
      const caps = [
        allQuestions.filter((q) => q.category === 'public_image').length,
        allQuestions.filter((q) => q.category === 'spec_basic').length,
        allQuestions.filter((q) => q.category === 'spec_law').length,
      ];
      const counts = this.computeWeightedPracticeCounts(deckSize, ratios, caps);
      const pickSmart = (catKey, count) => {
        if (count <= 0) return [];
        const pool = allQuestions.filter((q) => q.category === catKey);
        const wrong = shuffle(pool.filter((q) => wrongSet.has(q.id)));
        const unseen = shuffle(pool.filter((q) => !wrongSet.has(q.id) && !masteredSet.has(q.id)));
        const mastered = shuffle(pool.filter((q) => !wrongSet.has(q.id) && masteredSet.has(q.id)));
        const maxW = Math.max(1, Math.round(count * 0.35));
        const picked = wrong.slice(0, maxW);
        if (picked.length < count) picked.push(...unseen.slice(0, count - picked.length));
        if (picked.length < count) picked.push(...wrong.slice(maxW, maxW + (count - picked.length)));
        if (picked.length < count) picked.push(...mastered.slice(0, count - picked.length));
        return picked.slice(0, count);
      };
      return shuffle([
        ...pickSmart('public_image', counts[0]),
        ...pickSmart('spec_basic', counts[1]),
        ...pickSmart('spec_law', counts[2]),
      ]);
    },

    gradeExam(config, questions, answersMap, durationSeconds, optionOrders = {}) {
      let earnedScore = 0, maxScore = 0;
      let singleCorrect = 0, singleTotal = 0;
      let multiFullCorrect = 0, multiPartial = 0, multiTotal = 0;
      const resById = {};
      for (const q of questions) {
        const sel = answersMap[q.id] || new Set();
        const res = this.scoreQuestion(q, sel);
        resById[q.id] = res;
        earnedScore += res.points;
        maxScore += res.maxPoints;
        if (q.type !== 'multi') {
          singleTotal++;
          if (res.status === 'correct') singleCorrect++;
        } else {
          multiTotal++;
          if (res.status === 'correct') multiFullCorrect++;
          else if (res.status === 'partial') multiPartial++;
        }
      }
      const breakdown = [];
      for (const cat of CATEGORY_LIST) {
        const catQs = questions.filter((q) => q.category === cat.key);
        if (!catQs.length) continue;
        let full = 0, partial = 0, wrong = 0, catEarned = 0, catMax = 0;
        for (const q of catQs) {
          const r = resById[q.id];
          catEarned += r.points;
          catMax += r.maxPoints;
          if (r.status === 'correct') full++;
          else if (r.status === 'partial') partial++;
          else wrong++;
        }
        breakdown.push({
          categoryKey: cat.key,
          totalQuestions: catQs.length,
          fullCorrectCount: full,
          partialCount: partial,
          wrongCount: wrong,
          earnedPoints: catEarned,
          maxPoints: catMax,
        });
      }
      const passScore = Math.ceil(maxScore * ((config.passPercent || 75) / 100));
      const userAnswers = {};
      const savedOptionOrders = {};
      for (const q of questions) {
        userAnswers[q.id] = [...(answersMap[q.id] || new Set())].sort();
        if (optionOrders && Array.isArray(optionOrders[q.id]) && optionOrders[q.id].length) {
          savedOptionOrders[q.id] = optionOrders[q.id].slice();
        }
      }
      return {
        id: 'exam_' + Date.now() + '_' + Math.random().toString(36).slice(2, 7),
        timestampMillis: Date.now(),
        title: config.title,
        totalQuestions: questions.length,
        earnedScore,
        maxScore,
        passScore,
        passed: earnedScore >= passScore,
        durationSeconds: Math.max(1, durationSeconds),
        singleCorrect,
        singleTotal,
        multiFullCorrect,
        multiPartial,
        multiTotal,
        categoryBreakdown: breakdown,
        questionIds: questions.map((q) => q.id),
        userAnswers,
        optionOrders: savedOptionOrders,
      };
    },
  };

  // ==================== Safe Storage ====================

  function defaultProgress() {
    return {
      masteredIds: [],
      wrongCountMap: {},
      favoriteIds: [],
      totalAttemptedCount: 0,
      totalCorrectCount: 0,
      lastIndexByDeck: {},
      examHistory: [],
      removeWrongWhenMastered: true,
      shuffleOptions: false,
      themeMode: 'system',
      subjectRatios: { ...OFFICIAL_RATIOS },
      smartPracticeCount: 50,
      categoryPracticeLimit: 0,
    };
  }

  let storageAvailable = true;

  function loadProgress() {
    try {
      const raw = window.localStorage.getItem(STORAGE_KEY);
      if (!raw) return defaultProgress();
      const parsed = JSON.parse(raw);
      return {
        ...defaultProgress(),
        ...parsed,
        subjectRatios: { ...OFFICIAL_RATIOS, ...(parsed.subjectRatios || {}) },
        wrongCountMap: parsed.wrongCountMap || {},
        lastIndexByDeck: parsed.lastIndexByDeck || {},
        masteredIds: Array.isArray(parsed.masteredIds) ? parsed.masteredIds : [],
        favoriteIds: Array.isArray(parsed.favoriteIds) ? parsed.favoriteIds : [],
        examHistory: Array.isArray(parsed.examHistory) ? parsed.examHistory : [],
        shuffleOptions: Boolean(parsed.shuffleOptions),
      };
    } catch {
      storageAvailable = false;
      return defaultProgress();
    }
  }

  function saveProgress(prog) {
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(prog));
    } catch {
      storageAvailable = false;
    }
  }

  // ==================== App State ====================

  const state = {
    allQuestions: [],
    byId: {},
    topicCounts: {},
    categoryCaps: [204, 297, 122],
    progress: loadProgress(),
    routeStack: ['home'],

    // Home UI filters
    homeTypeFilter: 'all',

    // Topics UI filters
    topicsDomain: null,
    topicsOnlyWrong: false,
    topicsSort: 'syllabus',

    // Wrong book filters
    wrongCat: null,
    wrongTopic: null,

    // Favorites filter
    favCat: null,

    // Search state
    searchQuery: '',
    searchCat: null,

    // Exam setup state
    examPreset: 0,
    examCustomCount: 50,
    examCustomMinutes: 60,
    examPrioritizeWeak: false,

    // Active Practice session
    practice: null,

    // Active Exam session
    exam: null,
    examTimerId: null,
    latestExamRecord: null,

    // Active Modal
    modal: null,
  };

  function currentRoute() {
    return state.routeStack[state.routeStack.length - 1] || 'home';
  }

  function navigate(route) {
    state.routeStack.push(route);
    window.scrollTo(0, 0);
    render();
  }

  function goBack() {
    if (state.routeStack.length > 1) {
      state.routeStack.pop();
    } else {
      state.routeStack = ['home'];
    }
    window.scrollTo(0, 0);
    render();
  }

  function applyTheme() {
    const mode = state.progress.themeMode || 'system';
    let dark = false;
    if (mode === 'dark') dark = true;
    else if (mode === 'system') {
      dark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
    }
    document.documentElement.setAttribute('data-theme', dark ? 'dark' : 'light');
  }

  function showToast(msg) {
    const root = document.getElementById('toast-root');
    if (!root) return;
    root.innerHTML = `<div class="toast-msg">${esc(msg)}</div>`;
    clearTimeout(showToast._tid);
    showToast._tid = setTimeout(() => { root.innerHTML = ''; }, 2200);
  }

  function mutateProgress(fn) {
    fn(state.progress);
    saveProgress(state.progress);
    applyTheme();
  }

  function toggleShuffleOptions() {
    const next = !state.progress.shuffleOptions;
    mutateProgress((p) => { p.shuffleOptions = next; });
    const s = state.practice;
    if (s && s.questions.length && !s.isExamReview && !s.deckKey.startsWith('preview_')) {
      s.optionOrders = next ? QuizEngine.generateOptionOrders(s.questions) : {};
    }
    showToast(next ? '已开启打乱选项顺序' : '已关闭打乱选项顺序');
    render();
  }

  // ==================== Session Actions ====================

  function startSmartPractice(deckSize = null, studyMode = false) {
    const p = state.progress;
    const maxAvail = Math.max(1, state.allQuestions.length);
    const target = Math.max(1, Math.min(deckSize ?? p.smartPracticeCount, maxAvail));
    const deck = QuizEngine.generateWeightedPracticeDeck(
      state.allQuestions,
      target,
      p.subjectRatios,
      new Set(Object.keys(p.wrongCountMap)),
      new Set(p.masteredIds)
    );
    const r = p.subjectRatios;
    state.practice = {
      deckKey: 'weighted_smart',
      title: studyMode ? `智能背题（${deck.length}题）` : `智能刷题（${deck.length}题）`,
      subtitle: `公共图片 ${r.publicPercent}% · 专业基础 ${r.specBasicPercent}% · 法律法规 ${r.specLawPercent}%`,
      questions: deck,
      sourcePool: state.allQuestions,
      isSmartWeighted: true,
      currentIndex: 0,
      studyMode,
      isExamReview: false,
      isWrongBookSession: false,
      pendingSelections: {},
      submittedAnswers: {},
      optionOrders: state.progress.shuffleOptions ? QuizEngine.generateOptionOrders(deck) : {},
    };
    navigate('practice');
  }

  function startCategoryPractice(catKey, typeFilter = 'all', shuffled = false, studyMode = false, questionLimit = null) {
    let list = catKey ? state.allQuestions.filter((q) => q.category === catKey) : state.allQuestions.slice();
    if (typeFilter === 'single') list = list.filter((q) => q.type !== 'multi');
    else if (typeFilter === 'multi') list = list.filter((q) => q.type === 'multi');
    if (shuffled) list = shuffle(list);

    const baseKey = `${catKey || 'all'}_${typeFilter}${shuffled ? '_rnd' : ''}`;
    let savedIdx = 0;
    if (!shuffled) {
      savedIdx = Math.max(0, Math.min(state.progress.lastIndexByDeck[baseKey] || 0, Math.max(0, list.length - 1)));
    }

    const isLimited = questionLimit && questionLimit > 0 && questionLimit < list.length;
    let pool = list;
    let active = list;
    let startIdx = savedIdx;
    let deckKey = baseKey;
    if (isLimited) {
      if (!shuffled && savedIdx > 0 && savedIdx < list.length) {
        pool = [...list.slice(savedIdx), ...list.slice(0, savedIdx)];
      }
      active = pool.slice(0, questionLimit);
      startIdx = 0;
      deckKey = `${baseKey}_lim_${questionLimit}`;
    }

    const cat = catKey ? CATEGORIES[catKey] : null;
    const typeLabel = typeFilter === 'single' ? ' · 仅单选' : typeFilter === 'multi' ? ' · 仅多选' : '';
    const title = `${cat ? cat.shortName : '全库顺序刷题'}${typeLabel}${shuffled ? '（随机）' : ''}`;
    const subtitle = `${cat ? cat.weightDesc : '公共图片 + 专业基础 + 法律法规'}${isLimited ? ` · 本次 ${active.length}/${pool.length} 题` : ''}`;

    state.practice = {
      deckKey,
      title,
      subtitle,
      questions: active,
      sourcePool: pool,
      isSmartWeighted: false,
      currentIndex: startIdx,
      studyMode,
      isExamReview: false,
      isWrongBookSession: false,
      pendingSelections: {},
      submittedAnswers: {},
      optionOrders: state.progress.shuffleOptions ? QuizEngine.generateOptionOrders(active) : {},
    };
    navigate('practice');
  }

  function startTopicPractice(topic, studyMode = false, replaceCurrent = false) {
    const list = state.allQuestions.filter((q) => q.topic === topic);
    const deckKey = `topic_${topic}_all`;
    const savedIdx = !studyMode
      ? Math.max(0, Math.min(state.progress.lastIndexByDeck[deckKey] || 0, Math.max(0, list.length - 1)))
      : 0;
    state.practice = {
      deckKey,
      title: topic,
      subtitle: `知识点专题 · 共 ${list.length} 题`,
      questions: list,
      sourcePool: list,
      isSmartWeighted: false,
      currentIndex: savedIdx,
      studyMode,
      isExamReview: false,
      isWrongBookSession: false,
      pendingSelections: {},
      submittedAnswers: {},
      optionOrders: state.progress.shuffleOptions ? QuizEngine.generateOptionOrders(list) : {},
    };
    if (replaceCurrent && currentRoute() === 'practice') {
      window.scrollTo(0, 0);
      render();
    } else {
      navigate('practice');
    }
  }

  function startWrongBookPractice(catKey = null, studyMode = false) {
    const wm = state.progress.wrongCountMap;
    const list = state.allQuestions
      .filter((q) => wm[q.id] > 0)
      .filter((q) => !catKey || q.category === catKey)
      .sort((a, b) => (wm[b.id] || 0) - (wm[a.id] || 0));
    const cat = catKey ? CATEGORIES[catKey] : null;
    state.practice = {
      deckKey: `wrong_book_${catKey || 'all'}`,
      title: `错题重练${cat ? ' · ' + cat.shortName : ''}`,
      subtitle: state.progress.removeWrongWhenMastered ? '答对自动移出错题本' : `共 ${list.length} 道高频错题`,
      questions: list,
      sourcePool: list,
      isSmartWeighted: false,
      currentIndex: 0,
      studyMode,
      isExamReview: false,
      isWrongBookSession: true,
      pendingSelections: {},
      submittedAnswers: {},
      optionOrders: state.progress.shuffleOptions ? QuizEngine.generateOptionOrders(list) : {},
    };
    navigate('practice');
  }

  function startFavoritesPractice(catKey = null, studyMode = false) {
    const favSet = new Set(state.progress.favoriteIds);
    const list = state.allQuestions
      .filter((q) => favSet.has(q.id))
      .filter((q) => !catKey || q.category === catKey);
    const cat = catKey ? CATEGORIES[catKey] : null;
    state.practice = {
      deckKey: `favorites_${catKey || 'all'}`,
      title: `收藏专练${cat ? ' · ' + cat.shortName : ''}`,
      subtitle: `共 ${list.length} 道已收藏试题`,
      questions: list,
      sourcePool: list,
      isSmartWeighted: false,
      currentIndex: 0,
      studyMode,
      isExamReview: false,
      isWrongBookSession: false,
      pendingSelections: {},
      submittedAnswers: {},
      optionOrders: state.progress.shuffleOptions ? QuizEngine.generateOptionOrders(list) : {},
    };
    navigate('practice');
  }

  function openQuestionPreview(question, list, title = '题目详情') {
    const ctx = list && list.length ? list : [question];
    const idx = Math.max(0, ctx.findIndex((q) => q.id === question.id));
    state.practice = {
      deckKey: `preview_${question.id}`,
      title,
      subtitle: CATEGORIES[question.category]?.displayName || '',
      questions: ctx,
      sourcePool: ctx,
      isSmartWeighted: false,
      currentIndex: idx,
      studyMode: true,
      isExamReview: false,
      isWrongBookSession: false,
      pendingSelections: {},
      submittedAnswers: {},
      optionOrders: {},
    };
    navigate('practice');
  }

  function openExamReview(record, onlyIncorrect = false) {
    const allQs = record.questionIds.map((id) => state.byId[id]).filter(Boolean);
    const filtered = onlyIncorrect
      ? allQs.filter((q) => QuizEngine.scoreQuestion(q, new Set(record.userAnswers[q.id] || [])).status !== 'correct')
      : allQs;
    const submitted = {};
    for (const q of filtered) {
      submitted[q.id] = new Set(record.userAnswers[q.id] || []);
    }
    state.practice = {
      deckKey: `review_${record.id}`,
      title: `${onlyIncorrect ? '错题解析' : '试卷解析'} · ${record.title}`,
      subtitle: `得分 ${record.earnedScore}/${record.maxScore} 分`,
      questions: filtered,
      sourcePool: filtered,
      isSmartWeighted: false,
      currentIndex: 0,
      studyMode: false,
      isExamReview: true,
      isWrongBookSession: false,
      pendingSelections: {},
      submittedAnswers: submitted,
      optionOrders: record.optionOrders || {},
    };
    navigate('practice');
  }

  function resizeCurrentPracticeDeck(newCount) {
    const s = state.practice;
    if (!s || s.isExamReview || s.deckKey.startsWith('preview_')) return;
    if (s.isSmartWeighted) {
      const safe = Math.max(1, Math.min(newCount, state.allQuestions.length));
      mutateProgress((p) => { p.smartPracticeCount = safe; });
      const r = state.progress.subjectRatios;
      const deck = QuizEngine.generateWeightedPracticeDeck(
        state.allQuestions,
        safe,
        r,
        new Set(Object.keys(state.progress.wrongCountMap)),
        new Set(state.progress.masteredIds)
      );
      s.title = s.studyMode ? `智能背题（${deck.length}题）` : `智能刷题（${deck.length}题）`;
      s.subtitle = `公共图片 ${r.publicPercent}% · 专业基础 ${r.specBasicPercent}% · 法律法规 ${r.specLawPercent}%`;
      s.questions = deck;
      s.currentIndex = 0;
      s.pendingSelections = {};
      s.submittedAnswers = {};
      s.optionOrders = state.progress.shuffleOptions ? QuizEngine.generateOptionOrders(deck) : {};
      showToast(`已重新抽取 ${deck.length} 道智能刷题`);
      render();
      return;
    }
    const pool = s.sourcePool && s.sourcePool.length ? s.sourcePool : s.questions;
    const safe = Math.max(1, Math.min(newCount, pool.length));
    if (safe === s.questions.length) return;
    let resized;
    if (safe < s.questions.length) {
      resized = s.questions.slice(0, safe);
    } else {
      const existing = new Set(s.questions.map((q) => q.id));
      const extras = pool.filter((q) => !existing.has(q.id));
      resized = [...s.questions, ...extras].slice(0, safe);
    }
    const kept = new Set(resized.map((q) => q.id));
    s.questions = resized;
    s.currentIndex = Math.max(0, Math.min(s.currentIndex, resized.length - 1));
    Object.keys(s.pendingSelections).forEach((k) => { if (!kept.has(k)) delete s.pendingSelections[k]; });
    Object.keys(s.submittedAnswers).forEach((k) => { if (!kept.has(k)) delete s.submittedAnswers[k]; });
    if (state.progress.shuffleOptions) {
      const nextOrders = {};
      for (const q of resized) {
        nextOrders[q.id] = s.optionOrders?.[q.id] || QuizEngine.generateShuffledOptionOrder(q);
      }
      s.optionOrders = nextOrders;
    } else {
      s.optionOrders = {};
    }
    showToast(`本次题量已调整为 ${resized.length} 题`);
    render();
  }

  function setPracticeIndex(idx) {
    const s = state.practice;
    if (!s || !s.questions.length) return;
    const safe = Math.max(0, Math.min(idx, s.questions.length - 1));
    s.currentIndex = safe;
    const k = s.deckKey;
    if (k && !s.isExamReview && !k.startsWith('weighted_') && !k.startsWith('preview_') && !k.includes('_lim_')) {
      mutateProgress((p) => { p.lastIndexByDeck[k] = safe; });
    }
    window.scrollTo(0, 0);
    render();
  }

  function selectPracticeOption(q, label) {
    const s = state.practice;
    if (!s || s.studyMode || s.isExamReview || s.submittedAnswers[q.id]) return;
    if (q.type !== 'multi') {
      submitPracticeAnswer(q, new Set([label]));
    } else {
      const cur = new Set(s.pendingSelections[q.id] || []);
      if (cur.has(label)) cur.delete(label);
      else cur.add(label);
      s.pendingSelections[q.id] = cur;
      render();
    }
  }

  function submitPracticeAnswer(q, selectedSet) {
    const s = state.practice;
    if (!s || !selectedSet.size) return;
    const res = QuizEngine.scoreQuestion(q, selectedSet);
    const ok = res.status === 'correct';
    mutateProgress((p) => {
      const mSet = new Set(p.masteredIds);
      if (ok) {
        mSet.add(q.id);
        if (s.isWrongBookSession && p.removeWrongWhenMastered) {
          delete p.wrongCountMap[q.id];
        }
      } else {
        p.wrongCountMap[q.id] = (p.wrongCountMap[q.id] || 0) + 1;
        mSet.delete(q.id);
      }
      p.masteredIds = [...mSet];
      p.totalAttemptedCount++;
      if (ok) p.totalCorrectCount++;
    });
    s.submittedAnswers[q.id] = selectedSet;
    delete s.pendingSelections[q.id];
    render();
  }

  function toggleFavorite(qid) {
    mutateProgress((p) => {
      const set = new Set(p.favoriteIds);
      if (set.has(qid)) { set.delete(qid); showToast('已取消收藏'); }
      else { set.add(qid); showToast('已加入收藏夹'); }
      p.favoriteIds = [...set];
    });
    render();
  }

  // ==================== Exam Actions ====================

  function stopExamTimer() {
    if (state.examTimerId) {
      clearInterval(state.examTimerId);
      state.examTimerId = null;
    }
  }

  function getActiveExamConfig() {
    const r = { ...state.progress.subjectRatios };
    const weak = state.examPrioritizeWeak;
    const shuffleOpts = Boolean(state.progress.shuffleOptions);
    if (state.examPreset === 0) return { title: '标准考核模拟卷（50题）', totalQuestions: 50, durationMinutes: 60, ratios: r, passPercent: 75, prioritizeWeakQuestions: weak, shuffleOptions: shuffleOpts, isFullBank: false, untimed: false };
    if (state.examPreset === 1) return { title: '全量通关模拟考（全部 623 题）', totalQuestions: 623, durationMinutes: 0, ratios: { publicPercent: 33, specBasicPercent: 48, specLawPercent: 19 }, passPercent: 75, prioritizeWeakQuestions: weak, shuffleOptions: shuffleOpts, isFullBank: true, untimed: true };
    if (state.examPreset === 2) return { title: '快速模拟卷（25题）', totalQuestions: 25, durationMinutes: 30, ratios: r, passPercent: 75, prioritizeWeakQuestions: weak, shuffleOptions: shuffleOpts, isFullBank: false, untimed: false };
    if (state.examPreset === 3) return { title: '强化冲刺卷（100题）', totalQuestions: 100, durationMinutes: 90, ratios: r, passPercent: 75, prioritizeWeakQuestions: weak, shuffleOptions: shuffleOpts, isFullBank: false, untimed: false };
    return {
      title: `自定义模拟卷（${state.examCustomCount}题）`,
      totalQuestions: state.examCustomCount,
      durationMinutes: state.examCustomMinutes,
      ratios: r,
      passPercent: 75,
      prioritizeWeakQuestions: weak,
      shuffleOptions: shuffleOpts,
      isFullBank: false,
      untimed: false,
    };
  }

  function startMockExam(config) {
    stopExamTimer();
    const qs = QuizEngine.generateExamQuestions(
      state.allQuestions,
      config,
      new Set(Object.keys(state.progress.wrongCountMap)),
      new Set(state.progress.masteredIds)
    );
    state.exam = {
      config,
      questions: qs,
      currentIndex: 0,
      answers: {},
      flaggedIds: new Set(),
      optionOrders: config.shuffleOptions ? QuizEngine.generateOptionOrders(qs) : {},
      remainingSeconds: config.untimed ? 0 : config.durationMinutes * 60,
      elapsedSeconds: 0,
      isActive: true,
    };
    state.examTimerId = setInterval(() => {
      if (!state.exam || !state.exam.isActive) { stopExamTimer(); return; }
      state.exam.elapsedSeconds++;
      if (!state.exam.config.untimed) {
        state.exam.remainingSeconds = Math.max(0, state.exam.remainingSeconds - 1);
        if (state.exam.remainingSeconds === 0) {
          submitMockExam();
          return;
        }
      }
      const timerEl = document.getElementById('exam-timer-text');
      const timerWrap = document.getElementById('exam-timer-pill');
      if (timerEl) {
        timerEl.textContent = state.exam.config.untimed
          ? `正计时 ${formatSeconds(state.exam.elapsedSeconds)}`
          : formatSeconds(state.exam.remainingSeconds);
      }
      if (timerWrap && !state.exam.config.untimed && state.exam.remainingSeconds < 300) {
        timerWrap.classList.add('danger');
      }
    }, 1000);
    state.routeStack = ['home', 'exam_live'];
    window.scrollTo(0, 0);
    render();
  }

  function submitMockExam() {
    stopExamTimer();
    const ex = state.exam;
    if (!ex || !ex.questions.length) return;
    const record = QuizEngine.gradeExam(ex.config, ex.questions, ex.answers, ex.elapsedSeconds, ex.optionOrders);
    mutateProgress((p) => {
      const mSet = new Set(p.masteredIds);
      let att = 0, cor = 0;
      for (const q of ex.questions) {
        const sel = ex.answers[q.id] || new Set();
        const res = QuizEngine.scoreQuestion(q, sel);
        if (sel.size > 0) att++;
        if (res.status === 'correct') { cor++; mSet.add(q.id); }
        else { p.wrongCountMap[q.id] = (p.wrongCountMap[q.id] || 0) + 1; mSet.delete(q.id); }
      }
      p.masteredIds = [...mSet];
      p.totalAttemptedCount += att;
      p.totalCorrectCount += cor;
      p.examHistory = [record, ...p.examHistory].slice(0, 50);
    });
    ex.isActive = false;
    state.latestExamRecord = record;
    state.modal = null;
    state.routeStack = ['home', 'exam_result'];
    window.scrollTo(0, 0);
    render();
  }

  function abandonMockExam() {
    stopExamTimer();
    state.exam = null;
    state.modal = null;
    state.routeStack = ['home'];
    render();
  }

  // ==================== Export / Import Progress ====================

  function exportProgressJson() {
    const payload = JSON.stringify(state.progress, null, 2);
    const blob = new Blob([payload], { type: 'application/json;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `辐射安全刷题进度备份_${new Date().toISOString().slice(0, 10)}.json`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
    showToast('已导出进度备份文件');
  }

  function triggerImportProgress() {
    const input = document.createElement('input');
    input.type = 'file';
    input.accept = '.json,application/json';
    input.onchange = () => {
      const file = input.files && input.files[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = () => {
        try {
          const parsed = JSON.parse(String(reader.result || ''));
          if (typeof parsed !== 'object' || !parsed) throw new Error('格式无效');
          state.progress = {
            ...defaultProgress(),
            ...parsed,
            subjectRatios: { ...OFFICIAL_RATIOS, ...(parsed.subjectRatios || {}) },
            shuffleOptions: Boolean(parsed.shuffleOptions),
          };
          saveProgress(state.progress);
          applyTheme();
          state.modal = null;
          showToast('学习进度导入成功！');
          render();
        } catch {
          showToast('导入失败：JSON 文件格式不正确');
        }
      };
      reader.readAsText(file);
    };
    input.click();
  }

  // ==================== Inline SVG Icons ====================

  const ICO = {
    back: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M15 18l-6-6 6-6"/></svg>',
    search: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="7"/><path d="M21 21l-4.35-4.35"/></svg>',
    moon: '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12.79A9 9 0 1111.21 3 7 7 0 0021 12.79z"/></svg>',
    sun: '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="5"/><path d="M12 1v2M12 21v2M4.22 4.22l1.42 1.42M18.36 18.36l1.42 1.42M1 12h2M21 12h2M4.22 19.78l1.42-1.42M18.36 5.64l1.42-1.42"/></svg>',
    more: '<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><circle cx="12" cy="5" r="2"/><circle cx="12" cy="12" r="2"/><circle cx="12" cy="19" r="2"/></svg>',
    tune: '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M4 6h16M4 12h16M4 18h16"/><circle cx="8" cy="6" r="2" fill="currentColor"/><circle cx="16" cy="12" r="2" fill="currentColor"/><circle cx="10" cy="18" r="2" fill="currentColor"/></svg>',
    shuffle: '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="16 3 21 3 21 8"/><line x1="4" y1="20" x2="21" y2="3"/><polyline points="21 16 21 21 16 21"/><line x1="15" y1="15" x2="21" y2="21"/><line x1="4" y1="4" x2="9" y2="9"/></svg>',
    bookmark: '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M19 21l-7-5-7 5V5a2 2 0 012-2h10a2 2 0 012 2z"/></svg>',
    bookmarkFill: '<svg width="19" height="19" viewBox="0 0 24 24" fill="currentColor"><path d="M19 21l-7-5-7 5V5a2 2 0 012-2h10a2 2 0 012 2z"/></svg>',
    flag: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z"/><line x1="4" y1="22" x2="4" y2="15"/></svg>',
    flagFill: '<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z"/><rect x="3" y="14" width="2" height="8"/></svg>',
    grid: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/></svg>',
    trash: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6l-1 14a2 2 0 01-2 2H8a2 2 0 01-2-2L5 6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2"/></svg>',
    zoom: '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><circle cx="11" cy="11" r="7"/><path d="M21 21l-4.35-4.35M11 8v6M8 11h6"/></svg>',
    chevRight: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 18l6-6-6-6"/></svg>',
    close: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M18 6L6 18M6 6l12 12"/></svg>',
  };

  // ==================== View Renderers ====================

  function renderRatioBar(r) {
    const sum = Math.max(1, r.publicPercent + r.specBasicPercent + r.specLawPercent);
    return `
      <div class="ratio-bar">
        ${r.publicPercent > 0 ? `<div style="width:${(r.publicPercent * 100 / sum).toFixed(2)}%;background:#D97706"></div>` : ''}
        ${r.specBasicPercent > 0 ? `<div style="width:${(r.specBasicPercent * 100 / sum).toFixed(2)}%;background:#0E6B7E"></div>` : ''}
        ${r.specLawPercent > 0 ? `<div style="width:${(r.specLawPercent * 100 / sum).toFixed(2)}%;background:#4F46E5"></div>` : ''}
      </div>
      <div class="ratio-legends">
        <span class="legend-item"><span class="dot" style="background:#D97706"></span>公共图片 ${r.publicPercent}%</span>
        <span class="legend-item"><span class="dot" style="background:#0E6B7E"></span>专业基础 ${r.specBasicPercent}%</span>
        <span class="legend-item"><span class="dot" style="background:#4F46E5"></span>法律法规 ${r.specLawPercent}%</span>
      </div>`;
  }

  function renderQuickCountBar(label, current, total, allowUnlimited, presets, actionName, customAction) {
    const isCustom = !presets.includes(current);
    const customText = allowUnlimited && current <= 0 ? '全部' : (!allowUnlimited && current >= total ? '全量' : `${current}题`);
    return `
      <div class="quick-bar">
        <span class="quick-bar-label">${esc(label)}</span>
        ${presets.map((p) => `
          <button class="chip ${current === p ? 'selected' : ''}" data-action="${actionName}" data-val="${p}">
            ${p === 0 ? '全部' : `${p}题`}
          </button>`).join('')}
        <button class="chip ${isCustom ? 'amber-selected' : ''}" style="margin-left:auto" data-action="${customAction}">
          ${ICO.tune} ${isCustom ? customText : '自定义'}
        </button>
      </div>`;
  }

  function renderHome() {
    const p = state.progress;
    const r = p.subjectRatios;
    const total = state.allQuestions.length || 623;
    const masteredSet = new Set(p.masteredIds);
    const mastered = masteredSet.size;
    const wrongCnt = Object.keys(p.wrongCountMap).length;
    const favCnt = p.favoriteIds.length;
    const acc = p.totalAttemptedCount > 0 ? `${Math.floor(p.totalCorrectCount * 100 / p.totalAttemptedCount)}%` : '--';
    const bestScore = p.examHistory.length ? `${Math.max(...p.examHistory.map((e) => e.earnedScore))}分` : '--';
    const passedExams = p.examHistory.filter((e) => e.passed).length;
    const smartCount = Math.max(1, Math.min(p.smartPracticeCount, total));
    const smartShort = smartCount >= total ? '全量' : `${smartCount}题`;
    const weakTopics = new Set(state.allQuestions.filter((q) => p.wrongCountMap[q.id] > 0 && q.topic).map((q) => q.topic)).size;

    const bankCards = [
      { key: 'public_image', title: '公共题库 · 电离辐射图片题', sub: '单选 94 题 + 多选 110 题 · 考卷占比 30%', color: '#D97706', icon: '🖼️' },
      { key: 'spec_basic', title: '科研生产 · 电离辐射安全与防护基础', sub: '单选 217 题 + 多选 80 题（含 8 道图片题）· 专业占 60%', color: '#0E6B7E', icon: '⚛️' },
      { key: 'spec_law', title: '科研生产 · 核技术利用辐射安全法律法规', sub: '单选 68 题 + 多选 54 题 · 专业占 40%', color: '#4F46E5', icon: '⚖️' },
      { key: '', title: `全库合集 · 全部 ${total} 题`, sub: '涵盖公共图片题库与科研生产及其他完整题库', color: '#0E6B7E', icon: '📚' },
    ];

    const isDark = document.documentElement.getAttribute('data-theme') === 'dark';

    return `
      <header class="topbar">
        <div class="topbar-title-wrap">
          <div class="topbar-title">辐射安全考核刷题</div>
          <div class="topbar-sub">${isPortableMode() ? '单文件全平台离线版 · 可隔空投送共享' : '全平台 PWA 离线版 · 623 题全解析'}</div>
        </div>
        <button class="icon-btn" title="搜题" data-action="go-search">${ICO.search}</button>
        <button class="icon-btn" title="切换深浅主题" data-action="cycle-theme">${isDark ? ICO.sun : ICO.moon}</button>
        <button class="icon-btn" title="更多" data-action="open-more">${ICO.more}</button>
      </header>
      <main class="page-body">
        ${!storageAvailable ? `<div class="card" style="background:var(--amber-soft);border-color:var(--amber);font-size:12.5px">提示：当前处于隔空预览/无痕视图，刷新后进度不会自动保存；建议用 Safari / 浏览器打开，或通过右上角菜单导出 JSON 备份。</div>` : ''}

        <section class="hero-card">
          <div class="hero-top">
            <div>
              <div class="hero-label">总掌握进度（2022版题库）</div>
              <div><span class="hero-num">${mastered}</span><span class="hero-denom">/ ${total} 题</span></div>
            </div>
            <div class="hero-badge">
              <div class="hero-badge-val">${bestScore}</div>
              <div class="hero-badge-lbl">模考最高</div>
            </div>
          </div>
          <div class="hero-bar"><div class="hero-bar-fill" style="width:${(mastered * 100 / total).toFixed(1)}%"></div></div>
          <div class="hero-stats">
            <div><div class="hero-stat-val">${acc}</div><div class="hero-stat-lbl">累计正确率</div></div>
            <div><div class="hero-stat-val">${wrongCnt} 题</div><div class="hero-stat-lbl">待攻克错题</div></div>
            <div><div class="hero-stat-val">${passedExams}/${p.examHistory.length} 次</div><div class="hero-stat-lbl">模考通过</div></div>
          </div>
        </section>

        <section class="card accent-border">
          <div style="display:flex;align-items:center;gap:10px;margin-bottom:12px">
            <div class="deck-icon" style="background:var(--teal-soft);font-size:20px">⏱️</div>
            <div style="flex:1;min-width:0">
              <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap">
                <strong style="font-size:16px">模拟考试模式</strong>
                <span class="badge" style="background:var(--amber-soft);color:var(--amber)">公共 ${r.publicPercent}%</span>
                <button class="pill-btn" style="margin-left:auto" data-action="open-ratio">${ICO.tune} 调占比</button>
              </div>
              <div class="deck-sub">标准 50 题 / 120 分 / 60 分钟 · 40 单选 + 10 多选（90 分及格）</div>
            </div>
          </div>

          ${renderRatioBar(r)}

          <div style="margin-top:10px">
            ${renderQuickCountBar('刷题题量', smartCount, total, false, [20, 30, 50, 100], 'set-smart-count', 'open-smart-count')}
          </div>

          <div class="shuffle-box ${p.shuffleOptions ? 'active' : ''}" data-action="toggle-shuffle-options">
            <div style="display:flex;align-items:center;gap:8px;min-width:0">
              <span style="color:${p.shuffleOptions ? 'var(--teal)' : 'var(--text-sec)'};display:inline-flex">${ICO.shuffle}</span>
              <div style="min-width:0">
                <div style="font-size:13.5px;font-weight:600">打乱选项顺序</div>
                <div class="deck-sub">随机重排 A–E 选项与答案序号，防背字母</div>
              </div>
            </div>
            <span class="toggle-switch ${p.shuffleOptions ? 'on' : ''}" aria-checked="${p.shuffleOptions ? 'true' : 'false'}"><span class="toggle-knob"></span></span>
          </div>

          <div class="btn-row" style="margin-top:12px">
            <button class="btn btn-primary btn-flex" data-action="go-exam-setup">📝 标准模拟考</button>
            <button class="btn btn-amber btn-flex" data-action="start-smart">✨ 智能刷题 · ${smartShort}</button>
          </div>
          <div class="btn-row" style="margin-top:8px">
            <button class="btn btn-outline btn-sm btn-flex" data-action="start-full-practice">全量刷题（${total}题）</button>
            <button class="btn btn-outline btn-sm btn-flex" data-action="start-full-exam">全量模拟考（${total}题）</button>
          </div>
        </section>

        <section class="quick-grid">
          <button class="quick-tile" data-action="go-wrong">
            <div class="quick-tile-icon" style="background:var(--red-soft)">❗</div>
            <div class="quick-tile-title">错题本</div>
            <div class="quick-tile-badge">${wrongCnt} 题</div>
          </button>
          <button class="quick-tile" data-action="go-fav">
            <div class="quick-tile-icon" style="background:var(--amber-soft)">🔖</div>
            <div class="quick-tile-title">收藏夹</div>
            <div class="quick-tile-badge">${favCnt} 题</div>
          </button>
          <button class="quick-tile" data-action="start-study-all">
            <div class="quick-tile-icon" style="background:var(--green-soft)">📖</div>
            <div class="quick-tile-title">背题模式</div>
            <div class="quick-tile-badge">答案+解析</div>
          </button>
          <button class="quick-tile" data-action="go-history">
            <div class="quick-tile-icon" style="background:var(--law-soft)">📊</div>
            <div class="quick-tile-title">模考记录</div>
            <div class="quick-tile-badge">${p.examHistory.length} 场</div>
          </button>
        </section>

        <section class="card clickable" style="border-color:rgba(79,70,229,0.35)" data-action="go-topics">
          <div style="display:flex;align-items:center;gap:12px">
            <div class="deck-icon" style="background:var(--law-soft);font-size:20px">🎓</div>
            <div style="flex:1;min-width:0">
              <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap">
                <strong style="font-size:15.5px">知识点专题精练</strong>
                <span class="badge" style="background:var(--law-soft);color:var(--law)">21 专题 · 全解析</span>
              </div>
              <div class="deck-sub">${weakTopics > 0 ? `当前 ${weakTopics} 个专题含待攻克错题 · 支持刷题与精读解析` : '623 题逐题精析 + 速记口诀 + 法规依据 · 按考点查漏补缺'}</div>
            </div>
            <span style="color:var(--law)">${ICO.chevRight}</span>
          </div>
        </section>

        <section>
          <div class="section-header" style="margin-bottom:8px">
            <div class="section-title">分库专项刷题</div>
            <div style="display:flex;gap:6px">
              ${[['all', '全部题型'], ['single', '仅单选'], ['multi', '仅多选']].map(([k, lbl]) => `
                <button class="chip ${state.homeTypeFilter === k ? 'selected' : ''}" data-action="set-home-type" data-val="${k}">${lbl}</button>
              `).join('')}
            </div>
          </div>
          ${renderQuickCountBar('单次题量', p.categoryPracticeLimit, total, true, [0, 20, 30, 50], 'set-cat-limit', 'open-cat-limit')}
        </section>

        ${bankCards.map((bc) => {
          const qs = bc.key ? state.allQuestions.filter((q) => q.category === bc.key) : state.allQuestions;
          const done = qs.filter((q) => masteredSet.has(q.id)).length;
          const pct = qs.length ? (done * 100 / qs.length).toFixed(1) : 0;
          return `
            <div class="card clickable" data-action="start-cat-seq" data-cat="${bc.key}">
              <div class="deck-top">
                <div class="deck-icon" style="background:${bc.color}22;font-size:19px">${bc.icon}</div>
                <div class="deck-info">
                  <div class="deck-title">${esc(bc.title)}</div>
                  <div class="deck-sub">${esc(bc.sub)}</div>
                </div>
                <button class="icon-btn" title="随机刷此题库" style="color:${bc.color};background:${bc.color}1A;border-radius:50%" data-action="start-cat-rnd" data-cat="${bc.key}">${ICO.shuffle}</button>
              </div>
              <div class="deck-progress-row">
                <div class="mini-track"><div class="mini-fill" style="width:${pct}%;background:${bc.color}"></div></div>
                <span class="deck-count">${done} / ${qs.length}</span>
              </div>
            </div>`;
        }).join('')}
      </main>`;
  }

  function renderQuestionCard(q, opts) {
    const {
      displayNumber, selectedSet, showAnswer, isSubmitted, isFavorite,
      isFlagged, showFlag, wrongCount, onTopicClickEnabled, showSubmitMulti, showRedo,
      optionOrder, shuffleOptionsEnabled, canToggleShuffle,
    } = opts;
    const cat = CATEGORIES[q.category] || CATEGORIES.spec_basic;
    const isMulti = q.type === 'multi';
    const hasOptImg = q.options.some((o) => o.image);
    const correctSet = new Set(q.answer);
    const resolved = QuizEngine.resolveQuestionOptions(q, optionOrder);

    const optClass = (origLabel) => {
      const sel = selectedSet.has(origLabel);
      const cor = correctSet.has(origLabel);
      if (!showAnswer) return sel ? 'selected' : '';
      if (cor && sel) return 'correct-selected';
      if (!cor && sel) return 'wrong-selected';
      if (cor && !sel) return 'correct-missed';
      return '';
    };

    const optStatusIcon = (origLabel) => {
      if (!showAnswer) return '';
      const sel = selectedSet.has(origLabel);
      const cor = correctSet.has(origLabel);
      if (cor && sel) return '<span style="color:var(--green);font-weight:700">✓</span>';
      if (!cor && sel) return '<span style="color:var(--red);font-weight:700">✕</span>';
      if (cor && !sel) return '<span style="color:var(--green);font-weight:700">✓</span>';
      return '';
    };

    let feedbackHtml = '';
    if (showAnswer) {
      const scoring = isSubmitted ? QuizEngine.scoreQuestion(q, selectedSet) : null;
      let bg = 'var(--teal-soft)', accent = 'var(--teal)', head = '📖 背题模式 · 参考答案';
      if (scoring) {
        if (scoring.status === 'correct') { bg = 'var(--green-soft)'; accent = 'var(--green)'; head = `✅ 回答正确  +${scoring.points} 分`; }
        else if (scoring.status === 'partial') { bg = 'var(--partial-bg)'; accent = 'var(--partial)'; head = `⚠️ 少选部分得分  +${scoring.points} / ${scoring.maxPoints} 分`; }
        else if (scoring.status === 'unanswered') { bg = 'var(--red-soft)'; accent = 'var(--red)'; head = `⭕ 未作答  0 / ${scoring.maxPoints} 分`; }
        else { bg = 'var(--red-soft)'; accent = 'var(--red)'; head = `❌ 回答错误  0 / ${scoring.maxPoints} 分`; }
      }
      const displayCorrect = resolved.formatLabelsForDisplay(q.answer);
      const yours = selectedSet.size ? resolved.formatLabelsForDisplay(selectedSet) : '未选';
      feedbackHtml = `
        <div class="feedback-card" style="background:${bg};border-color:${accent}">
          <div class="feedback-head" style="color:${accent}">
            <span>${head}</span>
            ${showRedo ? `<button class="pill-btn" data-action="redo-question" data-qid="${esc(q.id)}">↺ 重做</button>` : ''}
          </div>
          <div class="feedback-answers">
            <strong style="color:var(--green)">正确答案：${esc(displayCorrect)}</strong>
            ${isSubmitted ? `<span>你的作答：<strong>${esc(yours)}</strong></span>` : ''}
          </div>
          ${resolved.isShuffled ? `<div style="margin-top:4px;font-size:12px;color:var(--text-sec)">选项已打乱 · 原题答案：${esc(q.answer.join('、'))}</div>` : ''}
          ${isMulti ? `<div style="margin-top:6px;font-size:12px;color:var(--text-sec)">评分说明：多选题每题 4 分，全对得 4 分，少选每个正确项得 1 分，错选不得分。</div>` : ''}
        </div>`;

      if (q.explanation || q.keyTip || q.topic) {
        feedbackHtml += `
          <div class="exp-card">
            <div class="exp-title">🎓 知识点解析</div>
            ${q.topic ? `
              <button class="topic-jump-chip" ${onTopicClickEnabled ? `data-action="jump-topic" data-topic="${esc(q.topic)}"` : 'disabled'}>
                <span>🏷️ ${esc(q.topic)}</span>
                ${onTopicClickEnabled ? `<span style="color:var(--teal);font-size:12px">专题练 ›</span>` : ''}
              </button>` : ''}
            ${resolved.isShuffled && q.explanation ? `<div class="exp-shuffle-note">选项已乱序（${esc(resolved.mappingSummary())}），解析中若提及字母对应原题序号。</div>` : ''}
            ${q.explanation ? `<div class="exp-body">${esc(q.explanation)}</div>` : ''}
            ${q.keyTip ? `
              <div class="keytip-box">
                <span style="font-size:16px">💡</span>
                <div>
                  <div class="keytip-label">考点速记</div>
                  <div class="keytip-text">${esc(q.keyTip)}</div>
                </div>
              </div>` : ''}
            ${q.reference ? `<div class="ref-row"><span>⚖️</span><span>依据：${esc(q.reference)}</span></div>` : ''}
          </div>`;
      }
    }

    return `
      <div class="q-meta-row">
        <span class="badge" style="background:${cat.color}22;color:${cat.color}">${esc(cat.shortName)}</span>
        <span class="badge" style="background:var(--teal-soft);color:var(--teal)">${isMulti ? '多选题 · 4分' : '单选题 · 2分'}</span>
        ${wrongCount > 0 ? `<span class="badge" style="background:var(--red-bg);color:var(--red)">错 ${wrongCount} 次</span>` : ''}
        <div style="margin-left:auto;display:flex;gap:4px">
          ${showFlag ? `<button class="icon-btn" style="color:${isFlagged ? '#D97706' : 'var(--text-sec)'}" title="标记疑难" data-action="toggle-flag" data-qid="${esc(q.id)}">${isFlagged ? ICO.flagFill : ICO.flag}</button>` : ''}
          <button class="icon-btn" style="color:${isFavorite ? '#D97706' : 'var(--text-sec)'}" title="收藏试题" data-action="toggle-fav" data-qid="${esc(q.id)}">${isFavorite ? ICO.bookmarkFill : ICO.bookmark}</button>
        </div>
      </div>

      <div class="q-stem">${displayNumber}. ${esc(q.stem)}</div>
      <div class="q-orig-row">
        <div class="q-orig-num">原题号：${esc(cat.shortName)} 第 ${q.number} 题</div>
        ${canToggleShuffle
          ? `<button class="chip ${shuffleOptionsEnabled ? 'selected' : ''}" style="padding:4px 8px;font-size:11.5px" data-action="toggle-shuffle-options">${ICO.shuffle} ${shuffleOptionsEnabled ? '选项乱序：开' : '打乱选项'}</button>`
          : (resolved.isShuffled ? `<span class="badge" style="background:var(--teal-soft);color:var(--teal);font-size:11px">选项已乱序</span>` : '')}
      </div>

      ${(q.stemImages || []).map((img, i) => `
        <div class="stem-img-card" data-action="zoom-img" data-file="${esc(img)}" data-cap="${esc(`题干配图${q.stemImages.length > 1 ? ' ' + (i + 1) : ''}`)}">
          <img src="${esc(getImageSrc(img))}" alt="题干配图" loading="eager" />
          <span class="zoom-hint">${ICO.zoom} 查看大图</span>
        </div>`).join('')}

      ${hasOptImg ? `
        <div class="options-grid">
          ${resolved.options.map((o) => `
            <div class="opt-img-card ${optClass(o.originalLabel)}" data-action="select-opt" data-label="${esc(o.originalLabel)}">
              <div class="opt-img-box">
                ${o.image ? `<img src="${esc(getImageSrc(o.image))}" alt="选项 ${esc(o.displayLabel)}" />
                  <button class="opt-zoom-btn" data-action="zoom-img" data-file="${esc(o.image)}" data-cap="${esc(`选项 ${o.displayLabel}${o.text ? '：' + o.text : ''}`)}">${ICO.zoom}</button>` : ''}
              </div>
              <div class="opt-img-footer">
                <span class="opt-badge ${isMulti ? 'multi' : ''}" style="width:26px;height:26px;font-size:13px">${esc(o.displayLabel)}</span>
                <span style="flex:1;font-size:13.5px;font-weight:500">${esc(o.text || '选项 ' + o.displayLabel)}</span>
                ${optStatusIcon(o.originalLabel)}
              </div>
            </div>`).join('')}
        </div>` : `
        <div class="options-list">
          ${resolved.options.map((o) => `
            <button class="opt-row ${optClass(o.originalLabel)}" ${showAnswer ? 'disabled' : ''} data-action="select-opt" data-label="${esc(o.originalLabel)}">
              <span class="opt-badge ${isMulti ? 'multi' : ''}">${esc(o.displayLabel)}</span>
              <span class="opt-text">${esc(o.text)}</span>
              ${optStatusIcon(o.originalLabel)}
            </button>`).join('')}
        </div>`}

      ${showSubmitMulti ? `
        <button class="btn btn-primary btn-full" style="margin-top:12px" ${selectedSet.size ? '' : 'disabled'} data-action="submit-multi">
          ${selectedSet.size ? `确认提交（已选 ${esc(resolved.formatLabelsForDisplay(selectedSet))}）` : '请选择至少一项后提交'}
        </button>` : ''}

      ${feedbackHtml}
      <div class="kbd-hint" style="margin-top:14px">键盘快捷键：← / → 切题 · A–E 或 1–5 选答案 · Enter 提交多选</div>
    `;
  }

  function renderPractice() {
    const s = state.practice;
    if (!s || !s.questions.length) {
      return `
        <header class="topbar">
          <button class="icon-btn" data-action="go-back">${ICO.back}</button>
          <div class="topbar-title-wrap"><div class="topbar-title">${esc(s?.title || '刷题练习')}</div></div>
        </header>
        <div class="empty-state">当前题单暂无题目</div>`;
    }
    const idx = Math.max(0, Math.min(s.currentIndex, s.questions.length - 1));
    const q = s.questions[idx];
    const isSubmitted = Boolean(s.submittedAnswers[q.id]);
    const selectedSet = isSubmitted ? s.submittedAnswers[q.id] : (s.pendingSelections[q.id] || new Set());
    const showAnswer = s.studyMode || s.isExamReview || isSubmitted;
    const poolSize = Math.max(s.sourcePool?.length || 0, s.questions.length);
    const canResize = !s.isExamReview && !s.deckKey.startsWith('preview_') && poolSize > 1;
    const alreadyInTopic = q.topic && s.deckKey.startsWith(`topic_${q.topic}_`);
    const pct = ((idx + 1) * 100 / s.questions.length).toFixed(2);

    return `
      <header class="topbar">
        <button class="icon-btn" data-action="go-back">${ICO.back}</button>
        <div class="topbar-title-wrap">
          <div class="topbar-title">${esc(s.title)}</div>
          ${s.subtitle ? `<div class="topbar-sub">${esc(s.subtitle)}</div>` : ''}
        </div>
        ${canResize ? `<button class="pill-btn" data-action="open-practice-resize">${ICO.tune} ${s.questions.length}题</button>` : ''}
        ${!s.isExamReview ? `<button class="pill-btn ${s.studyMode ? 'active' : ''}" data-action="toggle-study">${s.studyMode ? '👁 背题' : '背题'}</button>` : ''}
      </header>
      <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
      <main class="page-body has-bottombar" id="swipe-area">
        ${renderQuestionCard(q, {
          displayNumber: idx + 1,
          selectedSet,
          showAnswer,
          isSubmitted,
          isFavorite: state.progress.favoriteIds.includes(q.id),
          isFlagged: false,
          showFlag: false,
          wrongCount: state.progress.wrongCountMap[q.id] || 0,
          onTopicClickEnabled: Boolean(!alreadyInTopic && q.topic),
          showSubmitMulti: q.type === 'multi' && !showAnswer,
          showRedo: !s.isExamReview && isSubmitted,
          optionOrder: s.optionOrders?.[q.id] || null,
          shuffleOptionsEnabled: Boolean(state.progress.shuffleOptions),
          canToggleShuffle: !s.isExamReview && !s.deckKey.startsWith('preview_'),
        })}
      </main>
      <footer class="bottombar">
        <button class="pill-btn" ${idx <= 0 ? 'disabled' : ''} data-action="practice-prev">‹ 上一题</button>
        <button class="sheet-trigger" data-action="open-practice-sheet">${ICO.grid} ${idx + 1} / ${s.questions.length}</button>
        <button class="pill-btn" ${idx >= s.questions.length - 1 ? 'disabled' : ''} data-action="practice-next">下一题 ›</button>
      </footer>`;
  }

  function renderTopics() {
    const masteredSet = new Set(state.progress.masteredIds);
    const wrongMap = state.progress.wrongCountMap;
    const stats = STANDARD_TOPICS.map((meta) => {
      const qs = state.allQuestions.filter((q) => q.topic === meta.name);
      const mastered = qs.filter((q) => masteredSet.has(q.id)).length;
      const wrong = qs.filter((q) => wrongMap[q.id] > 0).length;
      const pub = qs.filter((q) => q.category === 'public_image').length;
      const bas = qs.filter((q) => q.category === 'spec_basic').length;
      const law = qs.filter((q) => q.category === 'spec_law').length;
      const dom = TOPIC_DOMAINS.find((d) => d.key === meta.domain);
      return { meta, dom, total: qs.length, mastered, wrong, pub, bas, law, ratio: qs.length ? mastered / qs.length : 0 };
    });

    let shown = stats.filter((it) => !state.topicsDomain || it.meta.domain === state.topicsDomain);
    if (state.topicsOnlyWrong) shown = shown.filter((it) => it.wrong > 0);
    if (state.topicsSort === 'weak') {
      shown = shown.slice().sort((a, b) => (b.wrong - a.wrong) || (a.ratio - b.ratio) || (a.meta.order - b.meta.order));
    } else if (state.topicsSort === 'low') {
      shown = shown.slice().sort((a, b) => (a.ratio - b.ratio) || (b.wrong - a.wrong) || (a.meta.order - b.meta.order));
    }

    const totalQs = state.allQuestions.length || 623;
    const weakTopics = stats.filter((s) => s.wrong > 0).length;
    const doneTopics = stats.filter((s) => s.total > 0 && s.mastered === s.total).length;

    return `
      <header class="topbar">
        <button class="icon-btn" data-action="go-back">${ICO.back}</button>
        <div class="topbar-title-wrap">
          <div class="topbar-title">知识点专题（${stats.length} 专题）</div>
          <div class="topbar-sub">623 题全配原理解析、口诀与法规依据</div>
        </div>
      </header>
      <main class="page-body">
        <div class="chip-scroll">
          <button class="chip ${!state.topicsDomain && !state.topicsOnlyWrong ? 'selected' : ''}" data-action="topics-domain" data-val="">全部 (${stats.length})</button>
          ${TOPIC_DOMAINS.map((d) => {
            const cnt = stats.filter((s) => s.meta.domain === d.key).length;
            return `<button class="chip ${state.topicsDomain === d.key ? 'selected' : ''}" data-action="topics-domain" data-val="${d.key}">${d.shortLabel} (${cnt})</button>`;
          }).join('')}
          <button class="chip ${state.topicsOnlyWrong ? 'red-selected' : ''}" data-action="topics-only-wrong">含错题 (${weakTopics})</button>
        </div>

        <div class="quick-bar">
          <span class="quick-bar-label">排序：</span>
          ${[['syllabus', '大纲顺序'], ['weak', '错题优先'], ['low', '掌握率低优先']].map(([k, lbl]) => `
            <button class="chip ${state.topicsSort === k ? 'selected' : ''}" data-action="topics-sort" data-val="${k}">${lbl}</button>
          `).join('')}
        </div>

        <div class="card" style="background:var(--teal-soft);border-color:var(--teal-border)">
          <div style="display:flex;justify-content:space-between;align-items:center;font-size:14.5px;font-weight:700">
            <span>🎓 考纲知识图谱总览</span>
            <span style="color:var(--teal)">${Math.floor(masteredSet.size * 100 / totalQs)}% 已掌握</span>
          </div>
          <div class="mini-track" style="margin:8px 0;background:var(--surface)"><div class="mini-fill" style="width:${(masteredSet.size * 100 / totalQs).toFixed(1)}%;background:var(--teal)"></div></div>
          <div style="display:flex;justify-content:space-between;font-size:12px">
            <span>已通关专题：${doneTopics} / ${stats.length}</span>
            <strong style="color:${weakTopics > 0 ? 'var(--red)' : 'var(--green)'}">${weakTopics > 0 ? `待补弱专题：${weakTopics} 个` : '全部专题暂无错题'}</strong>
          </div>
        </div>

        ${shown.length === 0 ? `<div class="empty-state">太棒了！当前筛选下没有含错题的专题</div>` : shown.map((it) => {
          const parts = [];
          if (it.pub) parts.push(`图片 ${it.pub}`);
          if (it.bas) parts.push(`基础 ${it.bas}`);
          if (it.law) parts.push(`法规 ${it.law}`);
          const pct = Math.floor(it.ratio * 100);
          return `
            <div class="card" style="${it.wrong > 0 ? 'border-color:rgba(220,38,38,0.4)' : ''}">
              <div style="display:flex;align-items:center;gap:10px">
                <div class="deck-icon" style="width:36px;height:36px;background:${it.dom.color}22;color:${it.dom.color};font-weight:800;font-size:14px">${String(it.meta.order).padStart(2, '0')}</div>
                <div style="flex:1;min-width:0">
                  <div style="font-size:15.5px;font-weight:600">${esc(it.meta.name)}</div>
                  <div class="deck-sub">共 ${it.total} 题${parts.length ? ' · ' + parts.join(' / ') : ''}</div>
                </div>
                ${it.wrong > 0
                  ? `<span class="badge" style="background:var(--red-bg);color:var(--red)">错 ${it.wrong} 题</span>`
                  : (it.total > 0 && it.mastered === it.total
                    ? `<span class="badge" style="background:var(--green-bg);color:var(--green)">✓ 已掌握</span>`
                    : `<span class="badge" style="background:${it.dom.color}20;color:${it.dom.color}">${it.dom.shortLabel}</span>`)}
              </div>
              <div class="deck-progress-row">
                <div class="mini-track"><div class="mini-fill" style="width:${pct}%;background:${it.mastered === it.total && it.total > 0 ? '#15803D' : it.dom.color}"></div></div>
                <span class="deck-count">掌握 ${it.mastered}/${it.total} (${pct}%)</span>
              </div>
              <div class="btn-row" style="margin-top:10px">
                <button class="btn btn-primary btn-sm btn-flex" data-action="topic-practice" data-topic="${esc(it.meta.name)}">▶ 专题刷题</button>
                <button class="btn btn-outline btn-sm btn-flex" data-action="topic-study" data-topic="${esc(it.meta.name)}">📖 精读解析</button>
              </div>
            </div>`;
        }).join('')}
      </main>`;
  }

  function renderExamSetup() {
    const cfg = getActiveExamConfig();
    const q = QuizEngine.quotaSummary(QuizEngine.computeExamQuota(cfg));
    const passScore = Math.ceil(q.maxScore * ((cfg.passPercent || 75) / 100));
    const presets = [
      { id: 0, title: '标准考核卷（推荐）', sub: '50 题 / 120 分 / 60 分钟 · 40 单选 + 10 多选（90 分及格）', tag: '官方标准' },
      { id: 1, title: '全量通关模式（全部 623 题）', sub: '覆盖两套题库全部 379 单选 + 244 多选 / 满分 1734 分 / 正计时不限时', tag: '全量 623 题' },
      { id: 2, title: '快速模拟卷', sub: '25 题 / 60 分 / 30 分钟 · 20 单选 + 5 多选，适合碎片时间自测', tag: '半程速测' },
      { id: 3, title: '考前强化冲刺卷', sub: '100 题 / 240 分 / 90 分钟 · 80 单选 + 20 多选，双倍题量高强度', tag: '高强度' },
      { id: 4, title: '自定义题量与时长', sub: '自由调整 20~100 题（80% 单选 + 20% 多选），结合各科占比灵活组卷', tag: '灵活配置' },
    ];

    return `
      <header class="topbar">
        <button class="icon-btn" data-action="go-back">${ICO.back}</button>
        <div class="topbar-title-wrap"><div class="topbar-title">模拟考试配置</div></div>
      </header>
      <main class="page-body has-bottombar">
        <div class="section-title">选择试卷模式</div>
        ${presets.map((pr) => `
          <div class="card clickable ${state.examPreset === pr.id ? 'accent-border' : ''}" style="${state.examPreset === pr.id ? 'background:var(--teal-soft)' : ''}" data-action="set-exam-preset" data-val="${pr.id}">
            <div style="display:flex;align-items:center;justify-content:space-between;gap:8px">
              <div>
                <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap">
                  <strong style="font-size:15px">${pr.title}</strong>
                  <span class="badge" style="background:${state.examPreset === pr.id ? 'var(--teal)' : 'var(--surface-alt)'};color:${state.examPreset === pr.id ? '#fff' : 'var(--text-sec)'}">${pr.tag}</span>
                </div>
                <div class="deck-sub" style="margin-top:4px">${pr.sub}</div>
              </div>
              ${state.examPreset === pr.id ? '<span style="color:var(--teal);font-size:18px;font-weight:800">✓</span>' : ''}
            </div>
          </div>`).join('')}

        ${state.examPreset === 4 ? `
          <div class="card">
            <div style="font-weight:700;margin-bottom:10px">自定义参数</div>
            <div style="font-size:13.5px;font-weight:600">总题量：<span id="exam-custom-cnt-lbl">${state.examCustomCount}</span> 题</div>
            <input type="range" min="20" max="100" step="10" value="${state.examCustomCount}" data-input="exam-custom-count" />
            <div style="font-size:13.5px;font-weight:600;margin-top:6px">考试时长：<span id="exam-custom-min-lbl">${state.examCustomMinutes}</span> 分钟</div>
            <input type="range" min="20" max="120" step="10" value="${state.examCustomMinutes}" data-input="exam-custom-min" />
          </div>` : ''}

        ${!cfg.isFullBank ? `
          <div class="card">
            <div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:8px">
              <strong style="font-size:15px">各科出题占比</strong>
              <button class="pill-btn" data-action="open-ratio">${ICO.tune} 调整占比</button>
            </div>
            ${renderRatioBar(cfg.ratios)}
          </div>` : ''}

        <div class="card">
          <div style="font-weight:700;margin-bottom:10px">${cfg.isFullBank ? '全量题库完整覆盖（两套题库无遗漏）' : '本卷精确题量与分值预览'}</div>
          <div class="ratio-bar">
            ${q.publicTotal > 0 ? `<div style="width:${(q.publicTotal * 100 / q.totalQuestions).toFixed(2)}%;background:#D97706"></div>` : ''}
            ${q.specBasicTotal > 0 ? `<div style="width:${(q.specBasicTotal * 100 / q.totalQuestions).toFixed(2)}%;background:#0E6B7E"></div>` : ''}
            ${q.specLawTotal > 0 ? `<div style="width:${(q.specLawTotal * 100 / q.totalQuestions).toFixed(2)}%;background:#4F46E5"></div>` : ''}
          </div>
          <div style="display:flex;flex-direction:column;gap:8px;margin-top:12px;font-size:13.5px">
            <div style="display:flex;justify-content:space-between"><span><span class="dot" style="background:#D97706"></span> 公共图片 (${q.publicSingle}单+${q.publicMulti}多=${q.publicTotal}题)</span><strong style="color:#D97706">${q.publicPoints} 分</strong></div>
            <div style="display:flex;justify-content:space-between"><span><span class="dot" style="background:#0E6B7E"></span> 专业基础 (${q.specBasicSingle}单+${q.specBasicMulti}多=${q.specBasicTotal}题)</span><strong style="color:#0E6B7E">${q.specBasicPoints} 分</strong></div>
            <div style="display:flex;justify-content:space-between"><span><span class="dot" style="background:#4F46E5"></span> 法律法规 (${q.specLawSingle}单+${q.specLawMulti}多=${q.specLawTotal}题)</span><strong style="color:#4F46E5">${q.specLawPoints} 分</strong></div>
          </div>
          <div style="border-top:1px solid var(--border);margin-top:10px;padding-top:10px;display:flex;justify-content:space-between;font-size:13.5px">
            <strong>${q.singleTotal} 单选 + ${q.multiTotal} 多选</strong>
            <strong style="color:var(--teal)">满分 ${q.maxScore} 分 · ${passScore} 分及格</strong>
          </div>
        </div>

        <div class="card" style="display:flex;flex-direction:column;gap:12px">
          <div class="switch-row">
            <div>
              <div style="font-weight:600;font-size:14.5px">优先抽取错题与未做题</div>
              <div class="deck-sub">开启后按当前各科占比优先从薄弱题抽卷</div>
            </div>
            <button class="toggle-switch ${state.examPrioritizeWeak ? 'on' : ''}" data-action="toggle-exam-weak"><span class="toggle-knob"></span></button>
          </div>
          <div style="border-top:1px solid var(--border)"></div>
          <div class="switch-row">
            <div>
              <div style="font-weight:600;font-size:14.5px">打乱选项顺序</div>
              <div class="deck-sub">随机重排各题 A–E 选项与答案序号，交卷按实际内容判分</div>
            </div>
            <button class="toggle-switch ${state.progress.shuffleOptions ? 'on' : ''}" data-action="toggle-shuffle-options"><span class="toggle-knob"></span></button>
          </div>
        </div>

        <div class="card" style="background:var(--surface-alt);font-size:13px;color:var(--text-sec)">
          <strong style="color:var(--text)">📋 考核判分规则</strong><br/>
          • 单选题：每题 2 分，不选、错选均不得分。<br/>
          • 多选题：每题 4 分，全对 4 分；少选每正确项 1 分；错选 0 分。<br/>
          • 合格标准：达到总分 75% 即为合格（标准 120 分卷 90 分及格）。<br/>
          • 交卷后自动生成分模块成绩单，并将错题/漏选题收录至错题本。
        </div>
      </main>
      <footer class="bottombar">
        <button class="btn btn-primary btn-full" data-action="launch-exam">
          ▶ ${cfg.untimed ? `开始全量模拟考（${q.totalQuestions} 题 · ${q.maxScore} 分 · 不限时）` : `开始模拟考试（${q.totalQuestions} 题 · ${q.maxScore} 分 · ${cfg.durationMinutes} 分钟）`}
        </button>
      </footer>`;
  }

  function renderExamLive() {
    const ex = state.exam;
    if (!ex || !ex.questions.length) return '';
    const idx = Math.max(0, Math.min(ex.currentIndex, ex.questions.length - 1));
    const q = ex.questions[idx];
    const selectedSet = ex.answers[q.id] || new Set();
    const answered = ex.questions.filter((x) => ex.answers[x.id]?.size > 0).length;
    const isUrgent = !ex.config.untimed && ex.remainingSeconds < 300;
    const pct = (answered * 100 / ex.questions.length).toFixed(2);

    return `
      <header class="topbar">
        <button class="icon-btn" data-action="confirm-exam-exit">${ICO.back}</button>
        <div style="flex:1;display:flex;justify-content:center">
          <div id="exam-timer-pill" class="pill-btn ${isUrgent ? 'danger' : ''}" style="font-size:14px;padding:6px 12px">
            ⏱ <span id="exam-timer-text">${ex.config.untimed ? `正计时 ${formatSeconds(ex.elapsedSeconds)}` : formatSeconds(ex.remainingSeconds)}</span>
          </div>
        </div>
        <button class="pill-btn active" data-action="confirm-exam-submit">交卷</button>
      </header>
      <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
      <main class="page-body has-bottombar" id="swipe-area">
        ${renderQuestionCard(q, {
          displayNumber: idx + 1,
          selectedSet,
          showAnswer: false,
          isSubmitted: false,
          isFavorite: state.progress.favoriteIds.includes(q.id),
          isFlagged: ex.flaggedIds.has(q.id),
          showFlag: true,
          wrongCount: 0,
          onTopicClickEnabled: false,
          showSubmitMulti: false,
          showRedo: false,
          optionOrder: ex.optionOrders?.[q.id] || null,
          shuffleOptionsEnabled: Boolean(ex.config.shuffleOptions),
          canToggleShuffle: false,
        })}
      </main>
      <footer class="bottombar">
        <button class="pill-btn" ${idx <= 0 ? 'disabled' : ''} data-action="exam-prev">‹ 上一题</button>
        <button class="sheet-trigger" data-action="open-exam-sheet">${ICO.grid} ${idx + 1}/${ex.questions.length}（已答 ${answered}）</button>
        ${idx === ex.questions.length - 1
          ? `<button class="pill-btn active" data-action="confirm-exam-submit">交卷</button>`
          : `<button class="pill-btn" data-action="exam-next">下一题 ›</button>`}
      </footer>`;
  }

  function renderExamResult() {
    const rec = state.latestExamRecord;
    if (!rec) return renderHome();
    const bg = rec.passed
      ? 'linear-gradient(135deg,#0F5132,#15803D,#16A34A)'
      : 'linear-gradient(135deg,#7F1D1D,#DC2626,#EA580C)';
    const wrongCnt = rec.categoryBreakdown.reduce((a, b) => a + b.wrongCount + b.partialCount, 0);

    return `
      <header class="topbar">
        <button class="icon-btn" data-action="go-home">${ICO.back}</button>
        <div class="topbar-title-wrap"><div class="topbar-title">模拟考成绩单</div></div>
      </header>
      <main class="page-body">
        <section style="border-radius:22px;padding:22px;color:#fff;text-align:center;background:${bg}">
          <span class="badge" style="background:rgba(255,255,255,0.2);color:#fff;padding:5px 12px;border-radius:20px">
            ${rec.passed ? `✅ 考核合格（≥ ${rec.passScore} 分）` : `❗ 暂未及格（及格线 ${rec.passScore} 分）`}
          </span>
          <div style="margin:12px 0 6px">
            <span style="font-size:50px;font-weight:800">${rec.earnedScore}</span>
            <span style="font-size:18px;opacity:0.88"> / ${rec.maxScore} 分</span>
          </div>
          <div style="font-size:13px;opacity:0.9">${esc(rec.title)} · 用时 ${formatSeconds(rec.durationSeconds)}</div>
        </section>

        <div class="btn-row">
          <div class="card btn-flex">
            <div class="deck-sub">单选题（2分/题）</div>
            <div style="font-size:16px;font-weight:700;margin:5px 0">${rec.singleCorrect} / ${rec.singleTotal}</div>
            <div style="font-size:12px;color:var(--teal)">得 ${rec.singleCorrect * 2} / ${rec.singleTotal * 2} 分</div>
          </div>
          <div class="card btn-flex">
            <div class="deck-sub">多选题（4分/题）</div>
            <div style="font-size:15px;font-weight:700;margin:5px 0">全对 ${rec.multiFullCorrect} · 漏选 ${rec.multiPartial}</div>
            <div style="font-size:12px;color:var(--teal)">共 ${rec.multiTotal} 题（满分 ${rec.multiTotal * 4} 分）</div>
          </div>
        </div>

        <div class="card">
          <div class="section-title" style="margin-bottom:12px">分模块得分分析</div>
          <div style="display:flex;flex-direction:column;gap:12px">
            ${rec.categoryBreakdown.map((cs) => {
              const cat = CATEGORIES[cs.categoryKey] || CATEGORIES.spec_basic;
              const pct = cs.maxPoints ? Math.min(100, (cs.earnedPoints * 100 / cs.maxPoints)).toFixed(1) : 0;
              return `
                <div>
                  <div style="display:flex;justify-content:space-between;font-size:14px">
                    <strong>${esc(cat.shortName)}</strong>
                    <strong style="color:${cat.color}">${cs.earnedPoints} / ${cs.maxPoints} 分</strong>
                  </div>
                  <div class="mini-track" style="margin:5px 0"><div class="mini-fill" style="width:${pct}%;background:${cat.color}"></div></div>
                  <div class="deck-sub">共 ${cs.totalQuestions} 题：全对 ${cs.fullCorrectCount} · 少选 ${cs.partialCount} · 错/漏 ${cs.wrongCount}</div>
                </div>`;
            }).join('')}
          </div>
        </div>

        <div style="display:flex;flex-direction:column;gap:10px">
          ${wrongCnt > 0 ? `<button class="btn btn-danger btn-full" data-action="review-exam-wrong">❗ 查看错题与漏选题解析（${wrongCnt} 题）</button>` : ''}
          <button class="btn btn-primary btn-full" data-action="review-exam-all">👁 查看全部 ${rec.totalQuestions} 题详细解析</button>
          <div class="btn-row">
            <button class="btn btn-outline btn-flex" data-action="go-exam-setup">🔄 再来一套</button>
            <button class="btn btn-outline btn-flex" data-action="go-home">🏠 返回首页</button>
          </div>
        </div>
      </main>`;
  }

  function renderQuestionRow(q, opts) {
    const { badgeText, badgeStyle, listKey, trailingAction, trailingIcon } = opts;
    const cat = CATEGORIES[q.category] || CATEGORIES.spec_basic;
    return `
      <div class="q-list-row">
        <div class="q-list-main" data-action="inspect-q" data-qid="${esc(q.id)}" data-list="${listKey}">
          <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap">
            <span class="badge" style="background:var(--teal-soft);color:var(--teal)">${esc(cat.shortName)} #${q.number}</span>
            <span class="badge" style="background:var(--surface-alt);color:var(--text-sec)">${q.type === 'multi' ? '多选' : '单选'}</span>
            ${(q.stemImages?.length || q.options.some((o) => o.image)) ? '<span style="font-size:12px">🖼️</span>' : ''}
            ${badgeText ? `<span class="badge" style="${badgeStyle}">${esc(badgeText)}</span>` : ''}
          </div>
          <div class="q-list-stem">${esc(q.stem)}</div>
          ${q.topic ? `<div style="margin-top:5px"><span class="badge" style="background:var(--law-soft);color:var(--law);font-size:11px">🏷️ ${esc(q.topic)}</span></div>` : ''}
          ${q.keyTip ? `<div class="q-list-tip">💡 ${esc(q.keyTip)}</div>` : ''}
        </div>
        ${trailingAction ? `<button class="icon-btn" style="color:var(--text-sec)" data-action="${trailingAction}" data-qid="${esc(q.id)}">${trailingIcon}</button>` : ''}
      </div>`;
  }

  function getFilteredWrongList() {
    const wm = state.progress.wrongCountMap;
    const catList = state.allQuestions
      .filter((q) => wm[q.id] > 0)
      .filter((q) => !state.wrongCat || q.category === state.wrongCat)
      .sort((a, b) => (wm[b.id] || 0) - (wm[a.id] || 0));
    const topicMap = {};
    for (const q of catList) if (q.topic) topicMap[q.topic] = (topicMap[q.topic] || 0) + 1;
    const weakTopics = Object.entries(topicMap).sort((a, b) => b[1] - a[1]);
    const activeTopic = state.wrongTopic && topicMap[state.wrongTopic] ? state.wrongTopic : null;
    const filtered = activeTopic ? catList.filter((q) => q.topic === activeTopic) : catList;
    return { catList, weakTopics, activeTopic, filtered };
  }

  function renderWrongBook() {
    const wm = state.progress.wrongCountMap;
    const totalWrong = Object.keys(wm).length;
    const { catList, weakTopics, activeTopic, filtered } = getFilteredWrongList();

    return `
      <header class="topbar">
        <button class="icon-btn" data-action="go-back">${ICO.back}</button>
        <div class="topbar-title-wrap"><div class="topbar-title">错题本（${totalWrong}）</div></div>
        ${totalWrong > 0 ? `<button class="pill-btn danger" data-action="confirm-clear-wrong">清空</button>` : ''}
      </header>
      <main class="page-body ${catList.length ? 'has-bottombar' : ''}">
        <div class="chip-scroll">
          <button class="chip ${!state.wrongCat ? 'selected' : ''}" data-action="wrong-cat" data-val="">全部 (${totalWrong})</button>
          ${CATEGORY_LIST.map((c) => {
            const cnt = state.allQuestions.filter((q) => q.category === c.key && wm[q.id] > 0).length;
            return `<button class="chip ${state.wrongCat === c.key ? 'selected' : ''}" data-action="wrong-cat" data-val="${c.key}">${c.shortName} (${cnt})</button>`;
          }).join('')}
        </div>

        ${weakTopics.length ? `
          <div class="chip-scroll">
            <button class="chip ${!activeTopic ? 'selected' : ''}" data-action="wrong-topic" data-val="">全部知识点</button>
            ${weakTopics.map(([t, cnt]) => `<button class="chip ${activeTopic === t ? 'law-selected' : ''}" data-action="wrong-topic" data-val="${esc(t)}">🏷️ ${esc(t)} (${cnt})</button>`).join('')}
          </div>` : ''}

        ${activeTopic ? `
          <button class="card clickable" style="background:var(--teal-soft);border-color:var(--teal-border);padding:11px 14px;display:flex;align-items:center;justify-content:space-between" data-action="topic-practice" data-topic="${esc(activeTopic)}">
            <strong style="font-size:13.5px">🎓 攻克「${esc(activeTopic)}」完整专题</strong>
            <span style="color:var(--teal)">${ICO.chevRight}</span>
          </button>` : ''}

        <div class="card switch-row" style="padding:11px 14px">
          <span style="font-size:13.5px;color:var(--text-sec)">错题重练答对后自动移出错题本</span>
          <button class="toggle-switch ${state.progress.removeWrongWhenMastered ? 'on' : ''}" data-action="toggle-auto-remove"><span class="toggle-knob"></span></button>
        </div>

        ${filtered.length === 0
          ? `<div class="empty-state">${totalWrong === 0 ? '太棒了！目前没有错题记录' : '该分类下暂无错题'}</div>`
          : filtered.map((q) => renderQuestionRow(q, {
              badgeText: `错 ${wm[q.id] || 1} 次`,
              badgeStyle: 'background:var(--red-bg);color:var(--red)',
              listKey: 'wrong',
              trailingAction: 'remove-wrong',
              trailingIcon: ICO.trash,
            })).join('')}
      </main>
      ${catList.length ? `
        <footer class="bottombar">
          <button class="btn btn-primary btn-flex" data-action="start-wrong-practice">▶ 错题重练（${catList.length} 题）</button>
          <button class="btn btn-outline" data-action="start-wrong-study">📖 精读解析</button>
        </footer>` : ''}`;
  }

  function getFilteredFavorites() {
    const favSet = new Set(state.progress.favoriteIds);
    return state.allQuestions
      .filter((q) => favSet.has(q.id))
      .filter((q) => !state.favCat || q.category === state.favCat);
  }

  function renderFavorites() {
    const favCnt = state.progress.favoriteIds.length;
    const favSet = new Set(state.progress.favoriteIds);
    const list = getFilteredFavorites();

    return `
      <header class="topbar">
        <button class="icon-btn" data-action="go-back">${ICO.back}</button>
        <div class="topbar-title-wrap"><div class="topbar-title">收藏夹（${favCnt}）</div></div>
      </header>
      <main class="page-body ${list.length ? 'has-bottombar' : ''}">
        <div class="chip-scroll">
          <button class="chip ${!state.favCat ? 'selected' : ''}" data-action="fav-cat" data-val="">全部 (${favCnt})</button>
          ${CATEGORY_LIST.map((c) => {
            const cnt = state.allQuestions.filter((q) => q.category === c.key && favSet.has(q.id)).length;
            return `<button class="chip ${state.favCat === c.key ? 'selected' : ''}" data-action="fav-cat" data-val="${c.key}">${c.shortName} (${cnt})</button>`;
          }).join('')}
        </div>
        ${list.length === 0
          ? `<div class="empty-state">${favCnt === 0 ? '刷题时点击右上角书签即可收藏重点题目' : '该分类下暂无收藏'}</div>`
          : list.map((q) => renderQuestionRow(q, {
              listKey: 'fav',
              trailingAction: 'toggle-fav',
              trailingIcon: ICO.trash,
            })).join('')}
      </main>
      ${list.length ? `
        <footer class="bottombar">
          <button class="btn btn-primary btn-full" data-action="start-fav-practice">▶ 开始收藏专练（${list.length} 题）</button>
        </footer>` : ''}`;
  }

  function renderExamHistory() {
    const recs = state.progress.examHistory;
    return `
      <header class="topbar">
        <button class="icon-btn" data-action="go-back">${ICO.back}</button>
        <div class="topbar-title-wrap"><div class="topbar-title">模拟考试记录（${recs.length}）</div></div>
      </header>
      <main class="page-body">
        ${recs.length === 0 ? `<div class="empty-state">暂无模拟考试记录，快去完成首套模拟考吧</div>` : recs.map((rec) => `
          <div class="q-list-row">
            <div class="q-list-main" data-action="open-history-rec" data-id="${esc(rec.id)}">
              <div style="display:flex;align-items:center;gap:8px">
                <strong style="font-size:20px;color:${rec.passed ? 'var(--green)' : 'var(--red)'}">${rec.earnedScore} / ${rec.maxScore} 分</strong>
                <span class="badge" style="background:${rec.passed ? 'var(--green-bg)' : 'var(--red-bg)'};color:${rec.passed ? 'var(--green)' : 'var(--red)'}">${rec.passed ? '合格' : '未及格'}</span>
              </div>
              <div style="font-size:14px;font-weight:600;margin-top:4px">${esc(rec.title)}</div>
              <div class="deck-sub">${formatDateTime(rec.timestampMillis)} · 用时 ${formatSeconds(rec.durationSeconds)} · 单选对 ${rec.singleCorrect}/${rec.singleTotal} · 多选全对 ${rec.multiFullCorrect}/${rec.multiTotal}</div>
            </div>
            <button class="icon-btn" style="color:var(--text-sec)" data-action="del-history" data-id="${esc(rec.id)}">${ICO.trash}</button>
          </div>`).join('')}
      </main>`;
  }

  function getSearchResults() {
    const trimmed = state.searchQuery.trim();
    const base = state.searchCat ? state.allQuestions.filter((q) => q.category === state.searchCat) : state.allQuestions;
    if (!trimmed) return base.slice(0, 80);
    const kws = trimmed.toLowerCase().split(/\s+/).filter(Boolean);
    return base.filter((q) => {
      const hay = [
        q.number, q.topic, q.stem,
        ...q.options.map((o) => o.text),
        q.explanation, q.keyTip, q.reference,
      ].join(' ').toLowerCase();
      return kws.every((kw) => hay.includes(kw));
    });
  }

  function renderSearch() {
    const results = getSearchResults();
    const trimmed = state.searchQuery.trim();
    const topicNames = STANDARD_TOPICS.map((t) => t.name).filter((n) => state.topicCounts[n]);
    let matchedTopic = null;
    if (trimmed) {
      matchedTopic = topicNames.find((t) => t.toLowerCase() === trimmed.toLowerCase());
      if (!matchedTopic) {
        const partials = topicNames.filter((t) => t.toLowerCase().includes(trimmed.toLowerCase()));
        if (partials.length === 1) matchedTopic = partials[0];
      }
    }

    return `
      <header class="topbar">
        <button class="icon-btn" data-action="go-back">${ICO.back}</button>
        <div class="topbar-title-wrap"><div class="topbar-title">全库搜题（${state.allQuestions.length} 题）</div></div>
      </header>
      <main class="page-body">
        <div class="search-box">
          ${ICO.search}
          <input id="search-input" type="text" value="${esc(state.searchQuery)}" placeholder="搜题干、选项、知识点、解析、口诀或法规..." autocomplete="off" />
          ${state.searchQuery ? `<button class="icon-btn" style="width:28px;height:28px" data-action="clear-search">${ICO.close}</button>` : ''}
        </div>

        <div class="chip-scroll">
          <button class="chip ${!state.searchCat ? 'selected' : ''}" data-action="search-cat" data-val="">全部题库</button>
          ${CATEGORY_LIST.map((c) => `<button class="chip ${state.searchCat === c.key ? 'selected' : ''}" data-action="search-cat" data-val="${c.key}">${c.shortName}</button>`).join('')}
        </div>

        ${!trimmed ? `
          <div class="chip-scroll">
            ${topicNames.map((t) => `<button class="chip" style="background:var(--amber-soft);color:var(--text)" data-action="fill-search" data-val="${esc(t)}">🏷️ ${esc(t)} (${state.topicCounts[t]})</button>`).join('')}
          </div>` : ''}

        ${matchedTopic ? `
          <button class="card clickable" style="background:var(--teal-soft);border-color:var(--teal-border);padding:11px 14px;display:flex;align-items:center;justify-content:space-between" data-action="topic-practice" data-topic="${esc(matchedTopic)}">
            <strong style="font-size:13.5px">🎓 进入「${esc(matchedTopic)}」专题练习（${state.topicCounts[matchedTopic]} 题）</strong>
            <span style="color:var(--teal)">${ICO.chevRight}</span>
          </button>` : ''}

        <div class="deck-sub">${trimmed ? `找到 ${results.length} 道匹配试题` : `显示前 ${results.length} 题（支持按题干、知识点、口诀与法规检索）`}</div>

        <div id="search-results-wrap" style="display:flex;flex-direction:column;gap:10px">
          ${results.length === 0
            ? `<div class="empty-state">没有找到包含“${esc(state.searchQuery)}”的试题</div>`
            : results.map((q) => renderQuestionRow(q, {
                badgeText: `答案 ${q.answer.join('、')}`,
                badgeStyle: 'background:var(--green-bg);color:var(--green)',
                listKey: 'search',
              })).join('')}
        </div>
      </main>`;
  }

  // ==================== Modal Renderers ====================

  function renderModal() {
    const root = document.getElementById('modal-root');
    const m = state.modal;
    if (!m) { root.innerHTML = ''; return; }

    if (m.type === 'zoom') {
      const scale = m.scale || 1;
      root.innerHTML = `
        <div class="zoom-overlay" data-action="zoom-bg">
          <div class="zoom-topbar">
            <span class="zoom-caption">${esc(m.caption || '点击放大 · 双指可缩放')}</span>
            <div style="display:flex;gap:8px">
              <button class="pill-btn" data-action="zoom-step" data-delta="-0.5">－</button>
              <button class="pill-btn" data-action="zoom-reset">${Math.round(scale * 100)}%</button>
              <button class="pill-btn" data-action="zoom-step" data-delta="0.5">＋</button>
              <button class="icon-btn" style="color:#fff;background:rgba(255,255,255,0.16)" data-action="close-modal">${ICO.close}</button>
            </div>
          </div>
          <div class="zoom-stage">
            <div class="zoom-card" style="transform:scale(${scale})" data-action="zoom-toggle">
              <img src="${esc(getImageSrc(m.file))}" alt="${esc(m.caption)}" />
            </div>
          </div>
        </div>`;
      return;
    }

    if (m.type === 'ratio') {
      const d = m.draft;
      const maxSpec = Math.max(0, 100 - d.publicPercent);
      root.innerHTML = `
        <div class="modal-backdrop" data-action="backdrop-close">
          <div class="modal-panel" data-stop="1">
            <div class="modal-header">
              <div class="modal-title">调整各科出题占比</div>
              <button class="icon-btn" data-action="close-modal">${ICO.close}</button>
            </div>
            <div class="modal-body">
              <div class="quick-bar">
                ${RATIO_PRESETS.map((pr, idx) => `<button class="chip ${ratiosEqual(d, pr.ratios) ? 'selected' : ''}" data-action="ratio-preset" data-idx="${idx}">${pr.label}</button>`).join('')}
              </div>
              <div id="ratio-bar-live">${renderRatioBar(d)}</div>
              <div>
                <div style="display:flex;justify-content:space-between;align-items:center;font-size:13.5px">
                  <span><span class="dot" style="background:#D97706"></span> 公共图片题库</span>
                  <div style="display:flex;align-items:center;gap:8px">
                    <button class="stepper-btn" style="width:28px;height:28px;font-size:16px" data-action="ratio-step" data-k="pub" data-d="-5">−</button>
                    <strong id="ratio-pub-lbl" style="color:#D97706;width:38px;text-align:center">${d.publicPercent}%</strong>
                    <button class="stepper-btn" style="width:28px;height:28px;font-size:16px" data-action="ratio-step" data-k="pub" data-d="5">+</button>
                  </div>
                </div>
                <input id="ratio-pub-range" type="range" min="0" max="100" value="${d.publicPercent}" data-input="ratio-pub" style="accent-color:#D97706" />
              </div>
              <div>
                <div style="display:flex;justify-content:space-between;align-items:center;font-size:13.5px">
                  <span><span class="dot" style="background:#0E6B7E"></span> 专业 · 辐射防护基础</span>
                  <div style="display:flex;align-items:center;gap:8px">
                    <button class="stepper-btn" style="width:28px;height:28px;font-size:16px" ${maxSpec === 0 ? 'disabled' : ''} data-action="ratio-step" data-k="bas" data-d="-5">−</button>
                    <strong id="ratio-bas-lbl" style="color:#0E6B7E;width:38px;text-align:center">${d.specBasicPercent}%</strong>
                    <button class="stepper-btn" style="width:28px;height:28px;font-size:16px" ${maxSpec === 0 ? 'disabled' : ''} data-action="ratio-step" data-k="bas" data-d="5">+</button>
                  </div>
                </div>
                ${maxSpec > 0 ? `<input id="ratio-bas-range" type="range" min="0" max="${maxSpec}" value="${d.specBasicPercent}" data-input="ratio-bas" style="accent-color:#0E6B7E" />` : ''}
              </div>
              <div>
                <div style="display:flex;justify-content:space-between;align-items:center;font-size:13.5px">
                  <span><span class="dot" style="background:#4F46E5"></span> 专业 · 辐射安全法规</span>
                  <div style="display:flex;align-items:center;gap:8px">
                    <button class="stepper-btn" style="width:28px;height:28px;font-size:16px" ${maxSpec === 0 ? 'disabled' : ''} data-action="ratio-step" data-k="law" data-d="-5">−</button>
                    <strong id="ratio-law-lbl" style="color:#4F46E5;width:38px;text-align:center">${d.specLawPercent}%</strong>
                    <button class="stepper-btn" style="width:28px;height:28px;font-size:16px" ${maxSpec === 0 ? 'disabled' : ''} data-action="ratio-step" data-k="law" data-d="5">+</button>
                  </div>
                </div>
                ${maxSpec > 0 ? `<input id="ratio-law-range" type="range" min="0" max="${maxSpec}" value="${d.specLawPercent}" data-input="ratio-law" style="accent-color:#4F46E5" />` : ''}
              </div>
              <div class="deck-sub">提示：三科占比自动保持合计 100%，可设为 0% 排除某科。</div>
            </div>
            <div class="modal-footer">
              <button class="btn btn-outline btn-sm" data-action="close-modal">取消</button>
              <button class="btn btn-primary btn-sm" data-action="save-ratio">保存并生效</button>
            </div>
          </div>
        </div>`;
      return;
    }

    if (m.type === 'count') {
      const safeMax = Math.max(1, m.maxCount);
      const effMin = safeMax >= 5 ? 5 : 1;
      const step = safeMax >= 40 ? 5 : 1;
      const draft = Math.max(effMin, Math.min(safeMax, m.draft));
      const isFull = draft >= safeMax;
      const presets = [10, 20, 30, 50, 80, 100, 150, 200].filter((x) => x >= effMin && x < safeMax);
      const bd = m.showRatioPreview
        ? QuizEngine.computeWeightedPracticeCounts(draft, state.progress.subjectRatios, state.categoryCaps)
        : null;

      root.innerHTML = `
        <div class="modal-backdrop" data-action="backdrop-close">
          <div class="modal-panel" data-stop="1">
            <div class="modal-header">
              <div class="modal-title">${esc(m.title)}</div>
              <button class="icon-btn" data-action="close-modal">${ICO.close}</button>
            </div>
            <div class="modal-body">
              ${m.subtitle ? `<div class="deck-sub">${esc(m.subtitle)}</div>` : ''}
              <div class="quick-bar">
                ${presets.map((p) => `<button class="chip ${draft === p ? 'selected' : ''}" data-action="count-draft" data-val="${p}">${p}题</button>`).join('')}
                <button class="chip ${isFull ? 'selected' : ''}" data-action="count-draft" data-val="${safeMax}">${m.allowUnlimited ? `全部不限 (${safeMax}题)` : `全量 (${safeMax}题)`}</button>
              </div>
              <div class="stepper-box">
                <button class="stepper-btn" ${draft <= effMin ? 'disabled' : ''} data-action="count-step" data-d="${-step}">−</button>
                <div>
                  <div id="count-val-display" class="stepper-val">${m.allowUnlimited && isFull ? '全部不限' : `${draft} 题`}</div>
                  <div class="deck-sub" style="text-align:center">可选范围 ${effMin} ~ ${safeMax} 题</div>
                </div>
                <button class="stepper-btn" ${draft >= safeMax ? 'disabled' : ''} data-action="count-step" data-d="${step}">+</button>
              </div>
              ${safeMax > effMin ? `<input type="range" min="${effMin}" max="${safeMax}" value="${draft}" data-input="count-slider" />` : ''}
              ${bd ? `
                <div id="count-ratio-preview">
                  <div class="ratio-bar">
                    ${bd[0] > 0 ? `<div style="width:${(bd[0] * 100 / draft).toFixed(2)}%;background:#D97706"></div>` : ''}
                    ${bd[1] > 0 ? `<div style="width:${(bd[1] * 100 / draft).toFixed(2)}%;background:#0E6B7E"></div>` : ''}
                    ${bd[2] > 0 ? `<div style="width:${(bd[2] * 100 / draft).toFixed(2)}%;background:#4F46E5"></div>` : ''}
                  </div>
                  <div class="ratio-legends">
                    <span class="legend-item"><span class="dot" style="background:#D97706"></span>图片 ${bd[0]}题</span>
                    <span class="legend-item"><span class="dot" style="background:#0E6B7E"></span>基础 ${bd[1]}题</span>
                    <span class="legend-item"><span class="dot" style="background:#4F46E5"></span>法规 ${bd[2]}题</span>
                  </div>
                </div>` : ''}
            </div>
            <div class="modal-footer">
              <button class="btn btn-outline btn-sm" data-action="close-modal">取消</button>
              <button class="btn btn-primary btn-sm" data-action="save-count">${esc(m.confirmLabel || '保存并生效')}</button>
            </div>
          </div>
        </div>`;
      return;
    }

    if (m.type === 'sheet') {
      const isExam = m.mode === 'exam';
      const qs = isExam ? state.exam.questions : state.practice.questions;
      const curIdx = isExam ? state.exam.currentIndex : state.practice.currentIndex;
      const ansMap = isExam ? state.exam.answers : state.practice.submittedAnswers;
      const flags = isExam ? state.exam.flaggedIds : new Set();
      const answered = qs.filter((q) => ansMap[q.id]?.size > 0).length;

      root.innerHTML = `
        <div class="modal-backdrop" data-action="backdrop-close">
          <div class="modal-panel" data-stop="1">
            <div class="modal-header">
              <div class="modal-title">答题卡（已答 ${answered} / ${qs.length}）</div>
              <button class="icon-btn" data-action="close-modal">${ICO.close}</button>
            </div>
            <div class="modal-body">
              <div style="display:flex;gap:12px;font-size:12px;color:var(--text-sec);flex-wrap:wrap">
                ${isExam
                  ? `<span class="legend-item"><span class="dot" style="background:var(--teal)"></span>已答</span><span class="legend-item"><span class="dot" style="background:var(--surface-alt)"></span>未答</span><span class="legend-item"><span class="dot" style="background:var(--amber)"></span>疑难标记</span>`
                  : `<span class="legend-item"><span class="dot" style="background:var(--green)"></span>正确</span><span class="legend-item"><span class="dot" style="background:var(--partial)"></span>漏选</span><span class="legend-item"><span class="dot" style="background:var(--red)"></span>错题</span><span class="legend-item"><span class="dot" style="background:var(--surface-alt)"></span>未答</span>`}
              </div>
              <div class="sheet-grid">
                ${qs.map((q, idx) => {
                  const sel = ansMap[q.id];
                  let cls = '';
                  if (sel && sel.size > 0) {
                    if (isExam) cls = 'answered';
                    else {
                      const st = QuizEngine.scoreQuestion(q, sel).status;
                      cls = st === 'correct' ? 'correct' : st === 'partial' ? 'partial' : 'wrong';
                    }
                  }
                  return `
                    <button class="sheet-cell ${cls} ${idx === curIdx ? 'current' : ''}" data-action="sheet-jump" data-mode="${m.mode}" data-idx="${idx}">
                      ${idx + 1}
                      ${flags.has(q.id) ? '<span class="flag-dot"></span>' : ''}
                    </button>`;
                }).join('')}
              </div>
            </div>
          </div>
        </div>`;
      return;
    }

    if (m.type === 'more') {
      const themeNames = { system: '跟随系统', light: '浅色模式', dark: '深色模式' };
      root.innerHTML = `
        <div class="modal-backdrop" data-action="backdrop-close">
          <div class="modal-panel" data-stop="1">
            <div class="modal-header">
              <div class="modal-title">更多与共享工具</div>
              <button class="icon-btn" data-action="close-modal">${ICO.close}</button>
            </div>
            <div class="modal-body">
              <div class="menu-list">
                <button class="menu-item-btn" data-action="cycle-theme-modal"><span>🎨 主题模式</span><strong>${themeNames[state.progress.themeMode] || '跟随系统'}</strong></button>
                <button class="menu-item-btn" data-action="toggle-shuffle-options"><span>🔀 打乱选项顺序</span><strong>${state.progress.shuffleOptions ? '已开启' : '已关闭'}</strong></button>
                <button class="menu-item-btn" data-action="export-progress"><span>📤 导出学习进度备份（JSON）</span><span>›</span></button>
                <button class="menu-item-btn" data-action="import-progress"><span>📥 导入学习进度备份（JSON）</span><span>›</span></button>
                ${!isPortableMode() ? `<a class="menu-item-btn" style="text-decoration:none;color:inherit" href="./RadiationSafetyQuiz-Offline.html" download="辐射安全考核刷题-离线单文件版.html"><span>📦 下载单文件离线版（可隔空投送）</span><span>⬇</span></a>` : ''}
                <button class="menu-item-btn danger" data-action="confirm-reset-all"><span>🗑️ 清空全部学习记录</span><span>›</span></button>
              </div>
              <div class="deck-sub">
                ${isPortableMode()
                  ? '当前为单文件全量离线 HTML（内嵌 623 题解析 + 354 张配图），可直接隔空投送（AirDrop）或微信发给同事，iPhone / Android / 电脑打开即刷。'
                  : '在手机浏览器点击「分享 → 添加到主屏幕」即可离线全屏使用；也可下载上方单文件离线版直接隔空投送给他人。'}
              </div>
            </div>
          </div>
        </div>`;
      return;
    }

    if (m.type === 'confirm') {
      root.innerHTML = `
        <div class="modal-backdrop" data-action="backdrop-close">
          <div class="modal-panel" data-stop="1">
            <div class="modal-header">
              <div class="modal-title">${esc(m.title)}</div>
              <button class="icon-btn" data-action="close-modal">${ICO.close}</button>
            </div>
            <div class="modal-body">
              <div style="font-size:14.5px;line-height:1.6;white-space:pre-line">${esc(m.message)}</div>
            </div>
            <div class="modal-footer">
              <button class="btn btn-outline btn-sm" data-action="close-modal">${esc(m.cancelLabel || '取消')}</button>
              ${m.extraLabel ? `<button class="btn btn-primary btn-sm" data-action="confirm-extra">${esc(m.extraLabel)}</button>` : ''}
              <button class="btn ${m.danger ? 'btn-danger' : 'btn-primary'} btn-sm" data-action="confirm-ok">${esc(m.okLabel || '确认')}</button>
            </div>
          </div>
        </div>`;
    }
  }

  // ==================== Main Render ====================

  function render() {
    const app = document.getElementById('app');
    const r = currentRoute();
    if (r === 'home') app.innerHTML = renderHome();
    else if (r === 'practice') app.innerHTML = renderPractice();
    else if (r === 'topics') app.innerHTML = renderTopics();
    else if (r === 'exam_setup') app.innerHTML = renderExamSetup();
    else if (r === 'exam_live') app.innerHTML = renderExamLive();
    else if (r === 'exam_result') app.innerHTML = renderExamResult();
    else if (r === 'wrong_book') app.innerHTML = renderWrongBook();
    else if (r === 'favorites') app.innerHTML = renderFavorites();
    else if (r === 'exam_history') app.innerHTML = renderExamHistory();
    else if (r === 'search') app.innerHTML = renderSearch();
    renderModal();
  }

  // ==================== Event Delegation ====================

  document.addEventListener('click', (e) => {
    const target = e.target.closest('[data-action]');
    if (!target) return;
    if (target.disabled) return;

    const action = target.dataset.action;
    if (action === 'backdrop-close' && e.target !== target) return;
    if (action === 'zoom-bg' && e.target !== target) return;
    if (action === 'start-cat-rnd' || action === 'zoom-img' || action === 'toggle-fav' || action === 'toggle-flag' || action === 'remove-wrong' || action === 'del-history') {
      e.stopPropagation();
    }

    switch (action) {
      case 'go-back': goBack(); break;
      case 'go-home': state.routeStack = ['home']; render(); break;
      case 'go-search': navigate('search'); break;
      case 'go-topics': navigate('topics'); break;
      case 'go-wrong': navigate('wrong_book'); break;
      case 'go-fav': navigate('favorites'); break;
      case 'go-history': navigate('exam_history'); break;
      case 'go-exam-setup': navigate('exam_setup'); break;

      case 'cycle-theme':
      case 'cycle-theme-modal': {
        const order = ['system', 'light', 'dark'];
        mutateProgress((p) => { p.themeMode = order[(order.indexOf(p.themeMode) + 1) % 3]; });
        render();
        break;
      }

      case 'toggle-shuffle-options':
        toggleShuffleOptions();
        break;

      case 'open-more': state.modal = { type: 'more' }; renderModal(); break;
      case 'close-modal':
      case 'backdrop-close':
      case 'zoom-bg':
        state.modal = null; renderModal(); break;

      case 'open-ratio':
        state.modal = { type: 'ratio', draft: { ...state.progress.subjectRatios } };
        renderModal();
        break;
      case 'ratio-preset': {
        const idx = Number(target.dataset.idx);
        state.modal.draft = { ...RATIO_PRESETS[idx].ratios };
        renderModal();
        break;
      }
      case 'ratio-step': {
        const k = target.dataset.k, d = Number(target.dataset.d);
        if (k === 'pub') state.modal.draft = withPublicPercent(state.modal.draft, state.modal.draft.publicPercent + d);
        else if (k === 'bas') state.modal.draft = withSpecBasicPercent(state.modal.draft, state.modal.draft.specBasicPercent + d);
        else state.modal.draft = withSpecLawPercent(state.modal.draft, state.modal.draft.specLawPercent + d);
        renderModal();
        break;
      }
      case 'save-ratio':
        mutateProgress((p) => { p.subjectRatios = { ...state.modal.draft }; });
        state.modal = null;
        showToast('已保存三科出题占比');
        render();
        break;

      case 'set-smart-count':
        mutateProgress((p) => { p.smartPracticeCount = Number(target.dataset.val); });
        render();
        break;
      case 'open-smart-count': {
        const r = state.progress.subjectRatios;
        state.modal = {
          type: 'count',
          target: 'smart',
          title: '调节智能刷题题目数',
          subtitle: `按当前三科占比（${r.publicPercent}/${r.specBasicPercent}/${r.specLawPercent}%）优先抽取错题与未掌握题`,
          draft: state.progress.smartPracticeCount,
          maxCount: state.allQuestions.length || 623,
          allowUnlimited: false,
          showRatioPreview: true,
          confirmLabel: '保存并生效',
        };
        renderModal();
        break;
      }
      case 'set-cat-limit':
        mutateProgress((p) => { p.categoryPracticeLimit = Number(target.dataset.val); });
        render();
        break;
      case 'open-cat-limit': {
        const maxC = state.allQuestions.length || 623;
        const cur = state.progress.categoryPracticeLimit;
        state.modal = {
          type: 'count',
          target: 'cat_limit',
          title: '调节分库单次刷题数',
          subtitle: '作用于下方分库顺序与随机刷题；设为「全部不限」时按完整题库断点续刷',
          draft: cur <= 0 ? maxC : cur,
          maxCount: maxC,
          allowUnlimited: true,
          showRatioPreview: false,
          confirmLabel: '保存并生效',
        };
        renderModal();
        break;
      }
      case 'open-practice-resize': {
        const s = state.practice;
        const poolSize = Math.max(s.sourcePool?.length || 0, s.questions.length);
        state.modal = {
          type: 'count',
          target: 'practice_live',
          title: '调节本次刷题数',
          subtitle: s.isSmartWeighted ? '调整后按当前三科占比重新抽题并保存偏好' : `当前题池共 ${poolSize} 题，可自由增减本次刷题题量`,
          draft: s.questions.length,
          maxCount: poolSize,
          allowUnlimited: false,
          showRatioPreview: s.isSmartWeighted,
          confirmLabel: s.isSmartWeighted ? '重新抽题' : '应用题量',
        };
        renderModal();
        break;
      }
      case 'count-draft':
        state.modal.draft = Number(target.dataset.val);
        renderModal();
        break;
      case 'count-step':
        state.modal.draft = Math.max(1, Math.min(state.modal.maxCount, state.modal.draft + Number(target.dataset.d)));
        renderModal();
        break;
      case 'save-count': {
        const m = state.modal;
        const val = m.allowUnlimited && m.draft >= m.maxCount ? 0 : m.draft;
        state.modal = null;
        if (m.target === 'smart') {
          mutateProgress((p) => { p.smartPracticeCount = Math.max(1, val); });
          showToast(`智能刷题题量已设为 ${val} 题`);
          render();
        } else if (m.target === 'cat_limit') {
          mutateProgress((p) => { p.categoryPracticeLimit = val; });
          showToast(val === 0 ? '分库刷题已设为全部不限' : `分库单次题量已设为 ${val} 题`);
          render();
        } else if (m.target === 'practice_live') {
          resizeCurrentPracticeDeck(val);
        }
        break;
      }

      case 'start-smart': startSmartPractice(null, false); break;
      case 'start-full-practice': startCategoryPractice(null, 'all', false, false, null); break;
      case 'start-study-all': startCategoryPractice(null, state.homeTypeFilter, false, true, null); break;
      case 'start-full-exam':
        startMockExam({ title: '全量通关模拟考（全部 623 题）', totalQuestions: 623, durationMinutes: 0, ratios: { publicPercent: 33, specBasicPercent: 48, specLawPercent: 19 }, passPercent: 75, prioritizeWeakQuestions: false, shuffleOptions: Boolean(state.progress.shuffleOptions), isFullBank: true, untimed: true });
        break;
      case 'set-home-type': state.homeTypeFilter = target.dataset.val; render(); break;
      case 'start-cat-seq': {
        const lim = state.progress.categoryPracticeLimit > 0 ? state.progress.categoryPracticeLimit : null;
        startCategoryPractice(target.dataset.cat || null, state.homeTypeFilter, false, false, lim);
        break;
      }
      case 'start-cat-rnd': {
        const lim = state.progress.categoryPracticeLimit > 0 ? state.progress.categoryPracticeLimit : null;
        startCategoryPractice(target.dataset.cat || null, state.homeTypeFilter, true, false, lim);
        break;
      }

      case 'select-opt': {
        const label = target.dataset.label;
        if (currentRoute() === 'practice') {
          const q = state.practice.questions[state.practice.currentIndex];
          if (q) selectPracticeOption(q, label);
        } else if (currentRoute() === 'exam_live') {
          const q = state.exam.questions[state.exam.currentIndex];
          if (q) {
            const cur = new Set(state.exam.answers[q.id] || []);
            if (q.type !== 'multi') state.exam.answers[q.id] = new Set([label]);
            else {
              if (cur.has(label)) cur.delete(label);
              else cur.add(label);
              if (cur.size) state.exam.answers[q.id] = cur;
              else delete state.exam.answers[q.id];
            }
            render();
          }
        }
        break;
      }
      case 'submit-multi': {
        const q = state.practice?.questions[state.practice.currentIndex];
        if (q) submitPracticeAnswer(q, state.practice.pendingSelections[q.id] || new Set());
        break;
      }
      case 'redo-question': {
        const qid = target.dataset.qid;
        if (state.practice && !state.practice.isExamReview) {
          delete state.practice.submittedAnswers[qid];
          delete state.practice.pendingSelections[qid];
          if (state.progress.shuffleOptions) {
            const targetQ = state.practice.questions.find((x) => x.id === qid);
            if (targetQ) {
              state.practice.optionOrders = state.practice.optionOrders || {};
              state.practice.optionOrders[qid] = QuizEngine.generateShuffledOptionOrder(targetQ);
            }
          }
          render();
        }
        break;
      }
      case 'toggle-study':
        if (state.practice && !state.practice.isExamReview) { state.practice.studyMode = !state.practice.studyMode; render(); }
        break;
      case 'toggle-fav': toggleFavorite(target.dataset.qid); break;
      case 'toggle-flag': {
        const qid = target.dataset.qid;
        if (state.exam) {
          if (state.exam.flaggedIds.has(qid)) state.exam.flaggedIds.delete(qid);
          else state.exam.flaggedIds.add(qid);
          render();
        }
        break;
      }
      case 'practice-prev': setPracticeIndex(state.practice.currentIndex - 1); break;
      case 'practice-next': setPracticeIndex(state.practice.currentIndex + 1); break;
      case 'open-practice-sheet': state.modal = { type: 'sheet', mode: 'practice' }; renderModal(); break;
      case 'exam-prev': state.exam.currentIndex = Math.max(0, state.exam.currentIndex - 1); window.scrollTo(0, 0); render(); break;
      case 'exam-next': state.exam.currentIndex = Math.min(state.exam.questions.length - 1, state.exam.currentIndex + 1); window.scrollTo(0, 0); render(); break;
      case 'open-exam-sheet': state.modal = { type: 'sheet', mode: 'exam' }; renderModal(); break;
      case 'sheet-jump': {
        const idx = Number(target.dataset.idx);
        state.modal = null;
        if (target.dataset.mode === 'exam') { state.exam.currentIndex = idx; window.scrollTo(0, 0); render(); }
        else setPracticeIndex(idx);
        break;
      }

      case 'jump-topic': startTopicPractice(target.dataset.topic, false, true); break;
      case 'topic-practice': startTopicPractice(target.dataset.topic, false, false); break;
      case 'topic-study': startTopicPractice(target.dataset.topic, true, false); break;
      case 'topics-domain': {
        const v = target.dataset.val || null;
        if (!v) { state.topicsDomain = null; state.topicsOnlyWrong = false; }
        else state.topicsDomain = state.topicsDomain === v ? null : v;
        render();
        break;
      }
      case 'topics-only-wrong': state.topicsOnlyWrong = !state.topicsOnlyWrong; render(); break;
      case 'topics-sort': state.topicsSort = target.dataset.val; render(); break;

      case 'set-exam-preset': state.examPreset = Number(target.dataset.val); render(); break;
      case 'toggle-exam-weak': state.examPrioritizeWeak = !state.examPrioritizeWeak; render(); break;
      case 'launch-exam': startMockExam(getActiveExamConfig()); break;
      case 'confirm-exam-submit': {
        const ex = state.exam;
        const ans = ex.questions.filter((q) => ex.answers[q.id]?.size > 0).length;
        const un = ex.questions.length - ans;
        let msg = `已作答 ${ans} / ${ex.questions.length} 题。`;
        if (un > 0) msg += `\n还有 ${un} 道题未作答，未答题将记 0 分。`;
        if (ex.flaggedIds.size > 0) msg += `\n你标记了 ${ex.flaggedIds.size} 道疑难题目。`;
        msg += '\n交卷后立即公布总分及分模块解析。';
        state.modal = { type: 'confirm', title: '确认交卷？', message: msg, cancelLabel: '继续检查', okLabel: '立即交卷', onOk: submitMockExam };
        renderModal();
        break;
      }
      case 'confirm-exam-exit':
        state.modal = {
          type: 'confirm',
          title: '退出模拟考试？',
          message: '当前考试正在计时中，放弃退出将不计入成绩记录；你也可以选择直接交卷判分。',
          cancelLabel: '继续考试',
          extraLabel: '直接交卷',
          okLabel: '放弃退出',
          danger: true,
          onExtra: submitMockExam,
          onOk: abandonMockExam,
        };
        renderModal();
        break;
      case 'review-exam-wrong': if (state.latestExamRecord) openExamReview(state.latestExamRecord, true); break;
      case 'review-exam-all': if (state.latestExamRecord) openExamReview(state.latestExamRecord, false); break;

      case 'wrong-cat': state.wrongCat = target.dataset.val || null; render(); break;
      case 'wrong-topic': {
        const v = target.dataset.val || null;
        state.wrongTopic = state.wrongTopic === v ? null : v;
        render();
        break;
      }
      case 'toggle-auto-remove': mutateProgress((p) => { p.removeWrongWhenMastered = !p.removeWrongWhenMastered; }); render(); break;
      case 'remove-wrong': mutateProgress((p) => { delete p.wrongCountMap[target.dataset.qid]; }); render(); break;
      case 'start-wrong-practice': startWrongBookPractice(state.wrongCat, false); break;
      case 'start-wrong-study': startWrongBookPractice(state.wrongCat, true); break;
      case 'confirm-clear-wrong':
        state.modal = {
          type: 'confirm',
          title: '清空错题本？',
          message: `确认移除全部 ${Object.keys(state.progress.wrongCountMap).length} 道错题记录吗？`,
          okLabel: '确认清空',
          danger: true,
          onOk: () => { mutateProgress((p) => { p.wrongCountMap = {}; }); state.modal = null; render(); },
        };
        renderModal();
        break;

      case 'fav-cat': state.favCat = target.dataset.val || null; render(); break;
      case 'start-fav-practice': startFavoritesPractice(state.favCat, false); break;

      case 'open-history-rec': {
        const rec = state.progress.examHistory.find((x) => x.id === target.dataset.id);
        if (rec) { state.latestExamRecord = rec; navigate('exam_result'); }
        break;
      }
      case 'del-history':
        mutateProgress((p) => { p.examHistory = p.examHistory.filter((x) => x.id !== target.dataset.id); });
        render();
        break;

      case 'search-cat': state.searchCat = target.dataset.val || null; render(); break;
      case 'clear-search': state.searchQuery = ''; render(); break;
      case 'fill-search': state.searchQuery = target.dataset.val; render(); break;

      case 'inspect-q': {
        const q = state.byId[target.dataset.qid];
        if (!q) break;
        const lk = target.dataset.list;
        if (lk === 'wrong') openQuestionPreview(q, getFilteredWrongList().filtered, '错题详情');
        else if (lk === 'fav') openQuestionPreview(q, getFilteredFavorites(), '收藏详情');
        else openQuestionPreview(q, getSearchResults(), '搜题结果');
        break;
      }

      case 'zoom-img':
        state.modal = { type: 'zoom', file: target.dataset.file, caption: target.dataset.cap, scale: 1 };
        renderModal();
        break;
      case 'zoom-step':
        state.modal.scale = Math.max(1, Math.min(4, (state.modal.scale || 1) + Number(target.dataset.delta)));
        renderModal();
        break;
      case 'zoom-reset': state.modal.scale = 1; renderModal(); break;
      case 'zoom-toggle': state.modal.scale = (state.modal.scale || 1) > 1.2 ? 1 : 2.2; renderModal(); break;

      case 'export-progress': exportProgressJson(); break;
      case 'import-progress': triggerImportProgress(); break;
      case 'confirm-reset-all':
        state.modal = {
          type: 'confirm',
          title: '清空全部学习记录？',
          message: '将清除所有刷题进度、错题本、收藏夹和模拟考试记录，此操作不可恢复。',
          okLabel: '确认清空',
          danger: true,
          onOk: () => {
            stopExamTimer();
            state.progress = defaultProgress();
            saveProgress(state.progress);
            applyTheme();
            state.latestExamRecord = null;
            state.modal = null;
            showToast('已清空学习记录');
            render();
          },
        };
        renderModal();
        break;

      case 'confirm-ok': if (state.modal?.onOk) state.modal.onOk(); break;
      case 'confirm-extra': if (state.modal?.onExtra) state.modal.onExtra(); break;
    }
  });

  // Live range sliders & search input (in-place DOM update during drag so iOS Safari never drops touch!)
  function syncRatioDomLive(d) {
    const bar = document.getElementById('ratio-bar-live');
    if (bar) bar.innerHTML = renderRatioBar(d);
    const pubLbl = document.getElementById('ratio-pub-lbl');
    const basLbl = document.getElementById('ratio-bas-lbl');
    const lawLbl = document.getElementById('ratio-law-lbl');
    if (pubLbl) pubLbl.textContent = `${d.publicPercent}%`;
    if (basLbl) basLbl.textContent = `${d.specBasicPercent}%`;
    if (lawLbl) lawLbl.textContent = `${d.specLawPercent}%`;
    const maxSpec = Math.max(0, 100 - d.publicPercent);
    const basR = document.getElementById('ratio-bas-range');
    const lawR = document.getElementById('ratio-law-range');
    if (basR) { basR.max = String(maxSpec); basR.value = String(d.specBasicPercent); }
    if (lawR) { lawR.max = String(maxSpec); lawR.value = String(d.specLawPercent); }
  }

  document.addEventListener('input', (e) => {
    const el = e.target;
    if (el.id === 'search-input') {
      const pos = el.selectionStart;
      state.searchQuery = el.value;
      render();
      const nextInput = document.getElementById('search-input');
      if (nextInput) {
        nextInput.focus();
        try { nextInput.setSelectionRange(pos, pos); } catch {}
      }
      return;
    }
    const kind = el.dataset.input;
    if (!kind) return;
    const val = Number(el.value);
    if (kind === 'ratio-pub') { state.modal.draft = withPublicPercent(state.modal.draft, val); syncRatioDomLive(state.modal.draft); }
    else if (kind === 'ratio-bas') { state.modal.draft = withSpecBasicPercent(state.modal.draft, val); syncRatioDomLive(state.modal.draft); }
    else if (kind === 'ratio-law') { state.modal.draft = withSpecLawPercent(state.modal.draft, val); syncRatioDomLive(state.modal.draft); }
    else if (kind === 'count-slider') {
      const maxC = state.modal.maxCount;
      const step = maxC >= 40 ? 5 : 1;
      const effMin = maxC >= 5 ? 5 : 1;
      const snapped = step > 1 && val < maxC - 2
        ? Math.max(effMin, Math.min(maxC, Math.round(val / step) * step))
        : Math.max(effMin, Math.min(maxC, Math.round(val)));
      state.modal.draft = snapped;
      const disp = document.getElementById('count-val-display');
      if (disp) disp.textContent = state.modal.allowUnlimited && snapped >= maxC ? '全部不限' : `${snapped} 题`;
      const prev = document.getElementById('count-ratio-preview');
      if (prev && state.modal.showRatioPreview) {
        const bd = QuizEngine.computeWeightedPracticeCounts(snapped, state.progress.subjectRatios, state.categoryCaps);
        prev.innerHTML = `
          <div class="ratio-bar">
            ${bd[0] > 0 ? `<div style="width:${(bd[0] * 100 / snapped).toFixed(2)}%;background:#D97706"></div>` : ''}
            ${bd[1] > 0 ? `<div style="width:${(bd[1] * 100 / snapped).toFixed(2)}%;background:#0E6B7E"></div>` : ''}
            ${bd[2] > 0 ? `<div style="width:${(bd[2] * 100 / snapped).toFixed(2)}%;background:#4F46E5"></div>` : ''}
          </div>
          <div class="ratio-legends">
            <span class="legend-item"><span class="dot" style="background:#D97706"></span>图片 ${bd[0]}题</span>
            <span class="legend-item"><span class="dot" style="background:#0E6B7E"></span>基础 ${bd[1]}题</span>
            <span class="legend-item"><span class="dot" style="background:#4F46E5"></span>法规 ${bd[2]}题</span>
          </div>`;
      }
    } else if (kind === 'exam-custom-count') {
      state.examCustomCount = val;
      const lbl = document.getElementById('exam-custom-cnt-lbl');
      if (lbl) lbl.textContent = String(val);
    } else if (kind === 'exam-custom-min') {
      state.examCustomMinutes = val;
      const lbl = document.getElementById('exam-custom-min-lbl');
      if (lbl) lbl.textContent = String(val);
    }
  });

  document.addEventListener('change', (e) => {
    const kind = e.target?.dataset?.input;
    if (!kind) return;
    if (kind === 'ratio-pub' || kind === 'ratio-bas' || kind === 'ratio-law' || kind === 'count-slider') {
      renderModal();
    } else if (kind === 'exam-custom-count' || kind === 'exam-custom-min') {
      render();
    }
  });

  // Touch horizontal swipe on Practice & Exam
  let touchStartX = 0, touchStartY = 0;
  document.addEventListener('touchstart', (e) => {
    if (state.modal || e.touches.length !== 1) return;
    touchStartX = e.touches[0].clientX;
    touchStartY = e.touches[0].clientY;
  }, { passive: true });

  document.addEventListener('touchend', (e) => {
    if (state.modal || !e.changedTouches.length) return;
    const r = currentRoute();
    if (r !== 'practice' && r !== 'exam_live') return;
    const dx = e.changedTouches[0].clientX - touchStartX;
    const dy = e.changedTouches[0].clientY - touchStartY;
    if (Math.abs(dx) < 60 || Math.abs(dx) < Math.abs(dy) * 1.5) return;
    if (r === 'practice' && state.practice) {
      if (dx < 0 && state.practice.currentIndex < state.practice.questions.length - 1) setPracticeIndex(state.practice.currentIndex + 1);
      else if (dx > 0 && state.practice.currentIndex > 0) setPracticeIndex(state.practice.currentIndex - 1);
    } else if (r === 'exam_live' && state.exam) {
      if (dx < 0 && state.exam.currentIndex < state.exam.questions.length - 1) { state.exam.currentIndex++; window.scrollTo(0, 0); render(); }
      else if (dx > 0 && state.exam.currentIndex > 0) { state.exam.currentIndex--; window.scrollTo(0, 0); render(); }
    }
  }, { passive: true });

  // Desktop keyboard shortcuts
  document.addEventListener('keydown', (e) => {
    if (e.target && (e.target.tagName === 'INPUT' || e.target.tagName === 'TEXTAREA')) return;
    if (state.modal) {
      if (e.key === 'Escape') { state.modal = null; renderModal(); }
      return;
    }
    const r = currentRoute();
    if (r !== 'practice' && r !== 'exam_live') return;
    const isPractice = r === 'practice';
    const session = isPractice ? state.practice : state.exam;
    if (!session || !session.questions.length) return;
    const q = session.questions[session.currentIndex];

    if (e.key === 'ArrowLeft') {
      if (session.currentIndex > 0) {
        if (isPractice) setPracticeIndex(session.currentIndex - 1);
        else { session.currentIndex--; window.scrollTo(0, 0); render(); }
      }
    } else if (e.key === 'ArrowRight') {
      if (session.currentIndex < session.questions.length - 1) {
        if (isPractice) setPracticeIndex(session.currentIndex + 1);
        else { session.currentIndex++; window.scrollTo(0, 0); render(); }
      }
    } else if (e.key === 'Enter' && isPractice && q.type === 'multi' && !session.studyMode && !session.isExamReview && !session.submittedAnswers[q.id]) {
      submitPracticeAnswer(q, session.pendingSelections[q.id] || new Set());
    } else {
      const keyMap = { '1': 'A', '2': 'B', '3': 'C', '4': 'D', '5': 'E', a: 'A', b: 'B', c: 'C', d: 'D', e: 'E' };
      const dispLbl = keyMap[e.key.toLowerCase()];
      const resolved = dispLbl ? QuizEngine.resolveQuestionOptions(q, session.optionOrders?.[q.id]) : null;
      const lbl = resolved ? resolved.displayToOriginal[dispLbl] : null;
      if (lbl) {
        if (isPractice) selectPracticeOption(q, lbl);
        else {
          const cur = new Set(session.answers[q.id] || []);
          if (q.type !== 'multi') session.answers[q.id] = new Set([lbl]);
          else {
            if (cur.has(lbl)) cur.delete(lbl);
            else cur.add(lbl);
            if (cur.size) session.answers[q.id] = cur;
            else delete session.answers[q.id];
          }
          render();
        }
      }
    }
  });

  // ==================== Bootstrap ====================

  async function init() {
    applyTheme();
    try {
      let payload;
      if (window.__INLINE_QUESTIONS__) {
        payload = window.__INLINE_QUESTIONS__;
      } else {
        const resp = await fetch('./data/questions.json');
        if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
        payload = await resp.json();
      }
      state.allQuestions = payload.questions || [];
      state.byId = {};
      state.topicCounts = {};
      let cPub = 0, cBas = 0, cLaw = 0;
      for (const q of state.allQuestions) {
        state.byId[q.id] = q;
        if (q.topic) state.topicCounts[q.topic] = (state.topicCounts[q.topic] || 0) + 1;
        if (q.category === 'public_image') cPub++;
        else if (q.category === 'spec_basic') cBas++;
        else if (q.category === 'spec_law') cLaw++;
      }
      state.categoryCaps = [cPub, cBas, cLaw];
      state.latestExamRecord = state.progress.examHistory[0] || null;
      render();

      // Register Service Worker only in HTTPS / Pages PWA mode
      if (!isPortableMode() && 'serviceWorker' in navigator && location.protocol.startsWith('http')) {
        navigator.serviceWorker.register('./sw.js').catch(() => {});
      }
    } catch (err) {
      document.getElementById('app').innerHTML = `
        <div class="empty-state">
          <div style="font-size:32px">⚠️</div>
          <div style="color:var(--red);font-weight:700">题库加载失败：${esc(err.message)}</div>
          <div style="font-size:13px">若您是直接双击打开 web/index.html，请改用生成的「辐射安全考核刷题-离线单文件版.html」（可隔空投送单文件直接打开）或通过网页链接访问。</div>
        </div>`;
    }
  }

  init();
})();
