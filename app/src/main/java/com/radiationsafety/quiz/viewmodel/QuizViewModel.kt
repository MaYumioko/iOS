package com.radiationsafety.quiz.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.radiationsafety.quiz.data.ProgressStore
import com.radiationsafety.quiz.data.QuestionRepository
import com.radiationsafety.quiz.engine.QuizEngine
import com.radiationsafety.quiz.model.AnswerStatus
import com.radiationsafety.quiz.model.BankStats
import com.radiationsafety.quiz.model.ExamConfig
import com.radiationsafety.quiz.model.ExamRecord
import com.radiationsafety.quiz.model.Question
import com.radiationsafety.quiz.model.QuestionCategory
import com.radiationsafety.quiz.model.SubjectRatios
import com.radiationsafety.quiz.model.ThemeMode
import com.radiationsafety.quiz.model.TypeFilter
import com.radiationsafety.quiz.model.UserProgress
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class PracticeSessionState(
    val deckKey: String = "",
    val title: String = "",
    val subtitle: String = "",
    val questions: List<Question> = emptyList(),
    val sourcePool: List<Question> = emptyList(),
    val isSmartWeighted: Boolean = false,
    val sessionRevision: Int = 0,
    val currentIndex: Int = 0,
    val studyMode: Boolean = false,
    val isExamReview: Boolean = false,
    val isWrongBookSession: Boolean = false,
    val pendingSelections: Map<String, Set<String>> = emptyMap(),
    val submittedAnswers: Map<String, Set<String>> = emptyMap(),
    val optionOrders: Map<String, List<String>> = emptyMap(),
)

data class ExamSessionState(
    val config: ExamConfig = ExamConfig.STANDARD,
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val answers: Map<String, Set<String>> = emptyMap(),
    val flaggedIds: Set<String> = emptySet(),
    val optionOrders: Map<String, List<String>> = emptyMap(),
    val remainingSeconds: Int = 3600,
    val elapsedSeconds: Int = 0,
    val isActive: Boolean = false,
    val isFinished: Boolean = false,
)

data class AppUiState(
    val isLoaded: Boolean = false,
    val loadError: String? = null,
    val stats: BankStats = BankStats(),
    val allQuestions: List<Question> = emptyList(),
    val topicCounts: Map<String, Int> = emptyMap(),
    val progress: UserProgress = UserProgress(),
    val practice: PracticeSessionState = PracticeSessionState(),
    val exam: ExamSessionState = ExamSessionState(),
    val latestExamRecord: ExamRecord? = null,
)

class QuizViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = QuestionRepository(application.applicationContext)
    private val progressStore = ProgressStore(application.applicationContext)

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private var examTimerJob: Job? = null

    init {
        viewModelScope.launch {
            runCatching {
                val payload = repository.loadQuestions()
                val savedProgress = progressStore.load()
                _uiState.update {
                    it.copy(
                        isLoaded = true,
                        stats = payload.stats,
                        allQuestions = payload.questions,
                        topicCounts = payload.questions
                            .filter { q -> q.topic.isNotBlank() }
                            .groupingBy { q -> q.topic }
                            .eachCount(),
                        progress = savedProgress,
                        latestExamRecord = savedProgress.examHistory.firstOrNull(),
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isLoaded = true, loadError = err.message ?: "题库加载失败")
                }
            }
        }
    }

    private fun updateProgress(transform: (UserProgress) -> UserProgress) {
        _uiState.update { state ->
            val updated = transform(state.progress)
            progressStore.save(updated)
            state.copy(progress = updated)
        }
    }

    // ==================== Practice Sessions ====================

    fun startWeightedSmartPractice(deckSize: Int? = null, studyMode: Boolean = false) {
        val state = _uiState.value
        val ratios = state.progress.subjectRatios
        val maxAvailable = state.allQuestions.size.coerceAtLeast(1)
        val targetSize = (deckSize ?: state.progress.smartPracticeCount).coerceIn(1, maxAvailable)
        val deck = QuizEngine.generateWeightedPracticeDeck(
            allQuestions = state.allQuestions,
            deckSize = targetSize,
            ratios = ratios,
            wrongIds = state.progress.wrongCountMap.keys,
            masteredIds = state.progress.masteredIds,
        )
        val orders = if (state.progress.shuffleOptions) QuizEngine.generateOptionOrders(deck) else emptyMap()
        _uiState.update {
            it.copy(
                practice = PracticeSessionState(
                    deckKey = "weighted_smart",
                    title = if (studyMode) "智能背题（${deck.size}题）" else "智能刷题（${deck.size}题）",
                    subtitle = "公共图片 ${ratios.publicPercent}% · 专业基础 ${ratios.specBasicPercent}% · 法律法规 ${ratios.specLawPercent}%",
                    questions = deck,
                    sourcePool = state.allQuestions,
                    isSmartWeighted = true,
                    sessionRevision = it.practice.sessionRevision + 1,
                    currentIndex = 0,
                    studyMode = studyMode,
                    optionOrders = orders,
                )
            )
        }
    }

    fun updateSubjectRatios(ratios: SubjectRatios) {
        updateProgress { p -> p.copy(subjectRatios = ratios) }
    }

    fun updateSmartPracticeCount(count: Int) {
        val maxAvailable = _uiState.value.allQuestions.size.coerceAtLeast(1)
        val safeCount = count.coerceIn(1, maxAvailable)
        updateProgress { p -> p.copy(smartPracticeCount = safeCount) }
    }

    fun updateCategoryPracticeLimit(limit: Int) {
        val maxAvailable = _uiState.value.allQuestions.size.coerceAtLeast(1)
        val safeLimit = if (limit <= 0 || limit >= maxAvailable) 0 else limit.coerceIn(1, maxAvailable)
        updateProgress { p -> p.copy(categoryPracticeLimit = safeLimit) }
    }

    fun startCategoryPractice(
        category: QuestionCategory?,
        typeFilter: TypeFilter = TypeFilter.ALL,
        shuffled: Boolean = false,
        studyMode: Boolean = false,
        resumeFromSaved: Boolean = true,
        questionLimit: Int? = null,
    ) {
        val state = _uiState.value
        var list = if (category != null) {
            state.allQuestions.filter { it.category == category.key }
        } else {
            state.allQuestions
        }
        list = when (typeFilter) {
            TypeFilter.ALL -> list
            TypeFilter.SINGLE -> list.filter { it.isSingle }
            TypeFilter.MULTI -> list.filter { it.isMulti }
        }
        if (shuffled) {
            list = list.shuffled()
        }
        val baseDeckKey = buildString {
            append(category?.key ?: "all")
            append("_")
            append(typeFilter.name.lowercase())
            if (shuffled) append("_rnd")
        }
        val savedIdx = if (!shuffled && resumeFromSaved) {
            (state.progress.lastIndexByDeck[baseDeckKey] ?: 0).coerceIn(0, (list.size - 1).coerceAtLeast(0))
        } else {
            0
        }
        val isLimited = questionLimit != null && questionLimit > 0 && questionLimit < list.size
        val pool: List<Question>
        val activeQuestions: List<Question>
        val startIndex: Int
        val deckKey: String

        if (isLimited) {
            val lim = questionLimit!!
            pool = if (!shuffled && savedIdx > 0 && savedIdx < list.size) {
                list.drop(savedIdx) + list.take(savedIdx)
            } else {
                list
            }
            activeQuestions = pool.take(lim)
            startIndex = 0
            deckKey = "${baseDeckKey}_lim_${lim}"
        } else {
            pool = list
            activeQuestions = list
            startIndex = savedIdx
            deckKey = baseDeckKey
        }

        val titlePrefix = category?.shortName ?: "全库顺序刷题"
        val title = buildString {
            append(titlePrefix)
            if (typeFilter != TypeFilter.ALL) append(" · ${typeFilter.label}")
            if (shuffled) append("（随机）")
        }
        val subtitle = buildString {
            append(if (category != null) category.weightDescription else "公共图片 + 专业基础 + 法律法规")
            if (isLimited) append(" · 本次 ${activeQuestions.size}/${pool.size} 题")
        }
        val orders = if (state.progress.shuffleOptions) QuizEngine.generateOptionOrders(activeQuestions) else emptyMap()
        _uiState.update {
            it.copy(
                practice = PracticeSessionState(
                    deckKey = deckKey,
                    title = title,
                    subtitle = subtitle,
                    questions = activeQuestions,
                    sourcePool = pool,
                    isSmartWeighted = false,
                    sessionRevision = it.practice.sessionRevision + 1,
                    currentIndex = startIndex,
                    studyMode = studyMode,
                    optionOrders = orders,
                )
            )
        }
    }

    fun startTopicPractice(
        topic: String,
        categoryFilter: QuestionCategory? = null,
        studyMode: Boolean = false,
        resumeFromSaved: Boolean = true,
    ) {
        val state = _uiState.value
        val list = state.allQuestions.filter { q ->
            q.topic == topic && (categoryFilter == null || q.category == categoryFilter.key)
        }
        val deckKey = "topic_${topic}_${categoryFilter?.key ?: "all"}"
        val savedIdx = if (resumeFromSaved && !studyMode) {
            (state.progress.lastIndexByDeck[deckKey] ?: 0).coerceIn(0, (list.size - 1).coerceAtLeast(0))
        } else {
            0
        }
        val subtitle = buildString {
            append("知识点专题")
            if (categoryFilter != null) append(" · ${categoryFilter.shortName}")
            append(" · 共 ${list.size} 题")
        }
        val orders = if (state.progress.shuffleOptions) QuizEngine.generateOptionOrders(list) else emptyMap()
        _uiState.update {
            it.copy(
                practice = PracticeSessionState(
                    deckKey = deckKey,
                    title = topic,
                    subtitle = subtitle,
                    questions = list,
                    sourcePool = list,
                    isSmartWeighted = false,
                    sessionRevision = it.practice.sessionRevision + 1,
                    currentIndex = savedIdx,
                    studyMode = studyMode,
                    optionOrders = orders,
                )
            )
        }
    }

    fun startWrongBookPractice(categoryFilter: QuestionCategory? = null, studyMode: Boolean = false) {
        val state = _uiState.value
        val wrongMap = state.progress.wrongCountMap
        val list = state.allQuestions
            .filter { it.id in wrongMap }
            .filter { categoryFilter == null || it.category == categoryFilter.key }
            .sortedByDescending { wrongMap[it.id] ?: 0 }
        val orders = if (state.progress.shuffleOptions) QuizEngine.generateOptionOrders(list) else emptyMap()
        _uiState.update {
            it.copy(
                practice = PracticeSessionState(
                    deckKey = "wrong_book_${categoryFilter?.key ?: "all"}",
                    title = "错题重练${categoryFilter?.let { " · ${it.shortName}" } ?: ""}",
                    subtitle = if (state.progress.removeWrongWhenMastered) "答对自动移出错题本" else "共 ${list.size} 道高频错题",
                    questions = list,
                    sourcePool = list,
                    isSmartWeighted = false,
                    sessionRevision = it.practice.sessionRevision + 1,
                    currentIndex = 0,
                    studyMode = studyMode,
                    isWrongBookSession = true,
                    optionOrders = orders,
                )
            )
        }
    }

    fun startFavoritesPractice(categoryFilter: QuestionCategory? = null, studyMode: Boolean = false) {
        val state = _uiState.value
        val favs = state.progress.favoriteIds
        val list = state.allQuestions
            .filter { it.id in favs }
            .filter { categoryFilter == null || it.category == categoryFilter.key }
        val orders = if (state.progress.shuffleOptions) QuizEngine.generateOptionOrders(list) else emptyMap()
        _uiState.update {
            it.copy(
                practice = PracticeSessionState(
                    deckKey = "favorites_${categoryFilter?.key ?: "all"}",
                    title = "收藏专练${categoryFilter?.let { " · ${it.shortName}" } ?: ""}",
                    subtitle = "共 ${list.size} 道已收藏试题",
                    questions = list,
                    sourcePool = list,
                    isSmartWeighted = false,
                    sessionRevision = it.practice.sessionRevision + 1,
                    currentIndex = 0,
                    studyMode = studyMode,
                    optionOrders = orders,
                )
            )
        }
    }

    fun resizeCurrentPracticeDeck(newCount: Int) {
        val state = _uiState.value
        val session = state.practice
        if (session.isExamReview || session.deckKey.startsWith("preview_")) return

        if (session.isSmartWeighted) {
            val maxAvailable = state.allQuestions.size.coerceAtLeast(1)
            val safeCount = newCount.coerceIn(1, maxAvailable)
            val ratios = state.progress.subjectRatios
            val deck = QuizEngine.generateWeightedPracticeDeck(
                allQuestions = state.allQuestions,
                deckSize = safeCount,
                ratios = ratios,
                wrongIds = state.progress.wrongCountMap.keys,
                masteredIds = state.progress.masteredIds,
            )
            val orders = if (state.progress.shuffleOptions) QuizEngine.generateOptionOrders(deck) else emptyMap()
            _uiState.update { cur ->
                val updatedProgress = cur.progress.copy(smartPracticeCount = safeCount)
                progressStore.save(updatedProgress)
                cur.copy(
                    progress = updatedProgress,
                    practice = cur.practice.copy(
                        title = if (cur.practice.studyMode) "智能背题（${deck.size}题）" else "智能刷题（${deck.size}题）",
                        subtitle = "公共图片 ${ratios.publicPercent}% · 专业基础 ${ratios.specBasicPercent}% · 法律法规 ${ratios.specLawPercent}%",
                        questions = deck,
                        sourcePool = cur.allQuestions,
                        sessionRevision = cur.practice.sessionRevision + 1,
                        currentIndex = 0,
                        pendingSelections = emptyMap(),
                        submittedAnswers = emptyMap(),
                        optionOrders = orders,
                    ),
                )
            }
            return
        }

        val pool = session.sourcePool.ifEmpty { session.questions }
        if (pool.isEmpty()) return
        val safeCount = newCount.coerceIn(1, pool.size)
        if (safeCount == session.questions.size) return

        val resized = if (safeCount < session.questions.size) {
            session.questions.take(safeCount)
        } else {
            val existingIds = session.questions.map { it.id }.toSet()
            val extras = pool.filter { it.id !in existingIds }
            (session.questions + extras).take(safeCount)
        }
        val keptIds = resized.map { it.id }.toSet()
        val nextIndex = session.currentIndex.coerceIn(0, (resized.size - 1).coerceAtLeast(0))
        val updatedOrders = if (state.progress.shuffleOptions) {
            resized.associate { q ->
                q.id to (session.optionOrders[q.id] ?: QuizEngine.generateShuffledOptionOrder(q))
            }
        } else {
            emptyMap()
        }

        _uiState.update { cur ->
            cur.copy(
                practice = cur.practice.copy(
                    questions = resized,
                    sourcePool = pool,
                    sessionRevision = cur.practice.sessionRevision + 1,
                    currentIndex = nextIndex,
                    pendingSelections = cur.practice.pendingSelections.filterKeys { it in keptIds },
                    submittedAnswers = cur.practice.submittedAnswers.filterKeys { it in keptIds },
                    optionOrders = updatedOrders,
                )
            )
        }
    }

    fun openSingleQuestionPreview(question: Question, contextList: List<Question>? = null, title: String = "题目详情") {
        val list = contextList?.takeIf { it.isNotEmpty() } ?: listOf(question)
        val idx = list.indexOfFirst { it.id == question.id }.coerceAtLeast(0)
        _uiState.update {
            it.copy(
                practice = PracticeSessionState(
                    deckKey = "preview_${question.id}",
                    title = title,
                    subtitle = question.questionCategory.displayName,
                    questions = list,
                    currentIndex = idx,
                    studyMode = true,
                )
            )
        }
    }

    fun openExamReview(record: ExamRecord, onlyIncorrect: Boolean = false) {
        val allQs = repository.getQuestionsByIds(record.questionIds)
        val filtered = if (onlyIncorrect) {
            allQs.filter { q ->
                val userSel = record.userAnswers[q.id].orEmpty().toSet()
                QuizEngine.scoreQuestion(q, userSel).status != AnswerStatus.CORRECT
            }
        } else {
            allQs
        }
        val submitted = filtered.associate { q ->
            q.id to record.userAnswers[q.id].orEmpty().toSet()
        }
        _uiState.update {
            it.copy(
                practice = PracticeSessionState(
                    deckKey = "review_${record.id}",
                    title = if (onlyIncorrect) "错题解析 · ${record.title}" else "试卷解析 · ${record.title}",
                    subtitle = "得分 ${record.earnedScore}/${record.maxScore} 分",
                    questions = filtered,
                    currentIndex = 0,
                    studyMode = false,
                    isExamReview = true,
                    submittedAnswers = submitted,
                    optionOrders = record.optionOrders,
                )
            )
        }
    }

    fun setPracticeIndex(index: Int) {
        _uiState.update { state ->
            val maxIdx = (state.practice.questions.size - 1).coerceAtLeast(0)
            val safeIdx = index.coerceIn(0, maxIdx)
            val key = state.practice.deckKey
            if (key.isNotEmpty() && !state.practice.isExamReview && !key.startsWith("weighted_") && !key.startsWith("preview_") && !key.contains("_lim_")) {
                val updatedProgress = state.progress.copy(
                    lastIndexByDeck = state.progress.lastIndexByDeck + (key to safeIdx)
                )
                progressStore.save(updatedProgress)
                state.copy(
                    progress = updatedProgress,
                    practice = state.practice.copy(currentIndex = safeIdx),
                )
            } else {
                state.copy(practice = state.practice.copy(currentIndex = safeIdx))
            }
        }
    }

    fun togglePracticeStudyMode() {
        _uiState.update { state ->
            if (state.practice.isExamReview) return@update state
            state.copy(practice = state.practice.copy(studyMode = !state.practice.studyMode))
        }
    }

    fun selectPracticeOption(question: Question, optionLabel: String) {
        val session = _uiState.value.practice
        if (session.studyMode || session.isExamReview) return
        if (question.id in session.submittedAnswers) return

        if (question.isSingle) {
            submitPracticeAnswer(question, setOf(optionLabel))
        } else {
            _uiState.update { state ->
                val current = state.practice.pendingSelections[question.id].orEmpty()
                val next = if (optionLabel in current) current - optionLabel else current + optionLabel
                state.copy(
                    practice = state.practice.copy(
                        pendingSelections = state.practice.pendingSelections + (question.id to next)
                    )
                )
            }
        }
    }

    fun submitMultiPracticeAnswer(question: Question) {
        val selected = _uiState.value.practice.pendingSelections[question.id].orEmpty()
        if (selected.isEmpty()) return
        submitPracticeAnswer(question, selected)
    }

    private fun submitPracticeAnswer(question: Question, selected: Set<String>) {
        val result = QuizEngine.scoreQuestion(question, selected)
        val isCorrect = result.status == AnswerStatus.CORRECT

        _uiState.update { state ->
            val oldProg = state.progress
            val newWrongMap = oldProg.wrongCountMap.toMutableMap()
            val newMastered = oldProg.masteredIds.toMutableSet()

            if (isCorrect) {
                newMastered.add(question.id)
                if (state.practice.isWrongBookSession && oldProg.removeWrongWhenMastered) {
                    newWrongMap.remove(question.id)
                }
            } else {
                newWrongMap[question.id] = (newWrongMap[question.id] ?: 0) + 1
                newMastered.remove(question.id)
            }

            val updatedProg = oldProg.copy(
                masteredIds = newMastered,
                wrongCountMap = newWrongMap,
                totalAttemptedCount = oldProg.totalAttemptedCount + 1,
                totalCorrectCount = oldProg.totalCorrectCount + if (isCorrect) 1 else 0,
            )
            progressStore.save(updatedProg)

            state.copy(
                progress = updatedProg,
                practice = state.practice.copy(
                    submittedAnswers = state.practice.submittedAnswers + (question.id to selected),
                    pendingSelections = state.practice.pendingSelections - question.id,
                ),
            )
        }
    }

    fun redoPracticeQuestion(questionId: String) {
        _uiState.update { state ->
            if (state.practice.isExamReview) return@update state
            val updatedOrders = if (state.progress.shuffleOptions) {
                val targetQ = state.practice.questions.firstOrNull { it.id == questionId }
                if (targetQ != null) {
                    state.practice.optionOrders + (questionId to QuizEngine.generateShuffledOptionOrder(targetQ))
                } else {
                    state.practice.optionOrders
                }
            } else {
                state.practice.optionOrders
            }
            state.copy(
                practice = state.practice.copy(
                    submittedAnswers = state.practice.submittedAnswers - questionId,
                    pendingSelections = state.practice.pendingSelections - questionId,
                    optionOrders = updatedOrders,
                )
            )
        }
    }

    // ==================== Mock Exam Mode ====================

    fun startMockExam(config: ExamConfig) {
        examTimerJob?.cancel()
        val state = _uiState.value
        val questions = QuizEngine.generateExamQuestions(
            allQuestions = state.allQuestions,
            config = config,
            wrongIds = state.progress.wrongCountMap.keys,
            masteredIds = state.progress.masteredIds,
        )
        val orders = if (config.shuffleOptions) QuizEngine.generateOptionOrders(questions) else emptyMap()
        val totalSeconds = if (config.untimed) 0 else config.durationMinutes * 60
        _uiState.update {
            it.copy(
                exam = ExamSessionState(
                    config = config,
                    questions = questions,
                    currentIndex = 0,
                    answers = emptyMap(),
                    flaggedIds = emptySet(),
                    optionOrders = orders,
                    remainingSeconds = totalSeconds,
                    elapsedSeconds = 0,
                    isActive = true,
                    isFinished = false,
                )
            )
        }
        startExamTimer()
    }

    private fun startExamTimer() {
        examTimerJob?.cancel()
        examTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val exam = _uiState.value.exam
                if (!exam.isActive || exam.isFinished) break
                val nextElapsed = exam.elapsedSeconds + 1
                if (exam.config.untimed) {
                    _uiState.update {
                        it.copy(exam = it.exam.copy(elapsedSeconds = nextElapsed))
                    }
                } else {
                    val nextRemaining = (exam.remainingSeconds - 1).coerceAtLeast(0)
                    _uiState.update {
                        it.copy(
                            exam = it.exam.copy(
                                remainingSeconds = nextRemaining,
                                elapsedSeconds = nextElapsed,
                            )
                        )
                    }
                    if (nextRemaining == 0) {
                        submitMockExam()
                        break
                    }
                }
            }
        }
    }

    fun setExamIndex(index: Int) {
        _uiState.update { state ->
            val maxIdx = (state.exam.questions.size - 1).coerceAtLeast(0)
            state.copy(exam = state.exam.copy(currentIndex = index.coerceIn(0, maxIdx)))
        }
    }

    fun selectExamOption(question: Question, optionLabel: String) {
        _uiState.update { state ->
            if (!state.exam.isActive || state.exam.isFinished) return@update state
            val current = state.exam.answers[question.id].orEmpty()
            val next = if (question.isSingle) {
                setOf(optionLabel)
            } else {
                if (optionLabel in current) current - optionLabel else current + optionLabel
            }
            val updatedMap = if (next.isEmpty()) {
                state.exam.answers - question.id
            } else {
                state.exam.answers + (question.id to next)
            }
            state.copy(exam = state.exam.copy(answers = updatedMap))
        }
    }

    fun toggleExamFlag(questionId: String) {
        _uiState.update { state ->
            val flags = state.exam.flaggedIds
            val next = if (questionId in flags) flags - questionId else flags + questionId
            state.copy(exam = state.exam.copy(flaggedIds = next))
        }
    }

    fun abandonMockExam() {
        examTimerJob?.cancel()
        _uiState.update { it.copy(exam = ExamSessionState()) }
    }

    fun submitMockExam(): ExamRecord? {
        examTimerJob?.cancel()
        val state = _uiState.value
        val exam = state.exam
        if (exam.questions.isEmpty()) return state.latestExamRecord

        val record = QuizEngine.gradeExam(
            examId = UUID.randomUUID().toString(),
            timestampMillis = System.currentTimeMillis(),
            config = exam.config,
            questions = exam.questions,
            userAnswers = exam.answers,
            durationSeconds = exam.elapsedSeconds.coerceAtLeast(1),
            optionOrders = exam.optionOrders,
        )

        // Auto-record wrong/unanswered/partial questions into wrong book & update mastery stats
        _uiState.update { cur ->
            val oldProg = cur.progress
            val newWrongMap = oldProg.wrongCountMap.toMutableMap()
            val newMastered = oldProg.masteredIds.toMutableSet()
            var attemptedDelta = 0
            var correctDelta = 0

            for (q in exam.questions) {
                val sel = exam.answers[q.id].orEmpty()
                val res = QuizEngine.scoreQuestion(q, sel)
                if (sel.isNotEmpty()) attemptedDelta++
                if (res.status == AnswerStatus.CORRECT) {
                    correctDelta++
                    newMastered.add(q.id)
                } else {
                    newWrongMap[q.id] = (newWrongMap[q.id] ?: 0) + 1
                    newMastered.remove(q.id)
                }
            }

            val updatedHistory = (listOf(record) + oldProg.examHistory).take(50)
            val updatedProg = oldProg.copy(
                masteredIds = newMastered,
                wrongCountMap = newWrongMap,
                totalAttemptedCount = oldProg.totalAttemptedCount + attemptedDelta,
                totalCorrectCount = oldProg.totalCorrectCount + correctDelta,
                examHistory = updatedHistory,
            )
            progressStore.save(updatedProg)

            cur.copy(
                progress = updatedProg,
                exam = cur.exam.copy(isActive = false, isFinished = true),
                latestExamRecord = record,
            )
        }
        return record
    }

    fun selectExamRecord(record: ExamRecord) {
        _uiState.update { it.copy(latestExamRecord = record) }
    }

    // ==================== Favorites, Wrong Book, Settings, Search ====================

    fun toggleFavorite(questionId: String) {
        updateProgress { p ->
            val next = if (questionId in p.favoriteIds) p.favoriteIds - questionId else p.favoriteIds + questionId
            p.copy(favoriteIds = next)
        }
    }

    fun removeFromWrongBook(questionId: String) {
        updateProgress { p ->
            p.copy(wrongCountMap = p.wrongCountMap - questionId)
        }
    }

    fun clearWrongBook() {
        updateProgress { p -> p.copy(wrongCountMap = emptyMap()) }
    }

    fun setRemoveWrongWhenMastered(enabled: Boolean) {
        updateProgress { p -> p.copy(removeWrongWhenMastered = enabled) }
    }

    fun setAutoAdvanceOnCorrect(enabled: Boolean) {
        updateProgress { p -> p.copy(autoAdvanceOnCorrect = enabled) }
    }

    fun setShuffleOptions(enabled: Boolean) {
        _uiState.update { state ->
            val updatedProg = state.progress.copy(shuffleOptions = enabled)
            progressStore.save(updatedProg)
            val session = state.practice
            val updatedPractice = if (session.questions.isNotEmpty() && !session.isExamReview && !session.deckKey.startsWith("preview_")) {
                session.copy(
                    optionOrders = if (enabled) QuizEngine.generateOptionOrders(session.questions) else emptyMap()
                )
            } else {
                session
            }
            state.copy(
                progress = updatedProg,
                practice = updatedPractice,
            )
        }
    }

    fun toggleShuffleOptions() {
        setShuffleOptions(!_uiState.value.progress.shuffleOptions)
    }

    fun cycleThemeMode() {
        updateProgress { p ->
            val next = when (p.themeMode) {
                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                ThemeMode.LIGHT -> ThemeMode.DARK
                ThemeMode.DARK -> ThemeMode.SYSTEM
            }
            p.copy(themeMode = next)
        }
    }

    fun deleteExamRecord(recordId: String) {
        updateProgress { p ->
            p.copy(examHistory = p.examHistory.filterNot { it.id == recordId })
        }
    }

    fun resetAllProgress() {
        examTimerJob?.cancel()
        progressStore.clearAll()
        _uiState.update {
            it.copy(
                progress = UserProgress(),
                latestExamRecord = null,
            )
        }
    }

    fun searchQuestions(query: String, categoryFilter: QuestionCategory?): List<Question> =
        repository.search(query, categoryFilter)

    override fun onCleared() {
        super.onCleared()
        examTimerJob?.cancel()
    }
}
