/**
 * EduAssess Frontend Application
 * Interacts with Spring Cloud API Gateway (http://localhost:9090)
 */

const API_GATEWAY = 'http://localhost:9090';

// Global App State
let appState = {
    token: localStorage.getItem('eduassess_token') || null,
    user: JSON.parse(localStorage.getItem('eduassess_user') || 'null'),
    currentExam: null,
    currentSubmissionId: null,
    examTimer: null,
    examTimeRemaining: 0,
    studentAnswers: {}, // { questionId: 'A' }
    allExams: []
};

// ==========================================
// INITIALIZATION & GATEWAY HEALTH
// ==========================================
document.addEventListener('DOMContentLoaded', () => {
    checkGatewayHealth();
    setInterval(checkGatewayHealth, 10000);
    renderAuthState();
});

async function checkGatewayHealth() {
    const indicator = document.getElementById('gatewayStatus');
    const dot = indicator.querySelector('.status-dot');
    const text = document.getElementById('gatewayStatusText');

    try {
        const response = await fetch(`${API_GATEWAY}/actuator/health`, { method: 'GET' });
        if (response.ok) {
            dot.className = 'status-dot online';
            text.textContent = 'API Gateway Online (9090)';
        } else {
            dot.className = 'status-dot offline';
            text.textContent = 'Gateway Responding with Errors';
        }
    } catch (e) {
        // Fallback check to public /exam/
        try {
            const fb = await fetch(`${API_GATEWAY}/exam/`, { method: 'GET' });
            if (fb.ok) {
                dot.className = 'status-dot online';
                text.textContent = 'API Gateway Online (9090)';
                return;
            }
        } catch (_) {}
        dot.className = 'status-dot offline';
        text.textContent = 'Gateway Offline (Start APIGateway)';
    }
}

// ==========================================
// AUTHENTICATION & SESSION
// ==========================================
function renderAuthState() {
    const navAuth = document.getElementById('navAuthSection');
    const guestHero = document.getElementById('guestHero');
    const adminDash = document.getElementById('adminDashboard');
    const studentPortal = document.getElementById('studentPortal');
    const examLive = document.getElementById('examLiveSection');

    if (appState.token && appState.user) {
        // Logged In
        navAuth.innerHTML = `
            <div class="user-badge">
                <span>👤</span>
                <span>${escapeHtml(appState.user.name)} (${escapeHtml(appState.user.role)})</span>
            </div>
            <button class="btn btn-outline btn-sm" onclick="handleLogout()">Sign Out</button>
        `;

        guestHero.classList.add('d-none');
        examLive.classList.add('d-none');

        if (appState.user.role === 'Admin') {
            adminDash.classList.remove('d-none');
            studentPortal.classList.add('d-none');
            loadAllExams();
        } else {
            studentPortal.classList.remove('d-none');
            adminDash.classList.add('d-none');
            loadStudentExams();
            loadStudentHistory();
        }
    } else {
        // Guest
        navAuth.innerHTML = `
            <button class="btn btn-outline btn-sm" onclick="showAuthModal('login')">Sign In</button>
            <button class="btn btn-primary btn-sm" onclick="showAuthModal('register')">Register</button>
        `;
        guestHero.classList.remove('d-none');
        adminDash.classList.add('d-none');
        studentPortal.classList.add('d-none');
        examLive.classList.add('d-none');
    }
}

async function handleLoginSubmit(event) {
    event.preventDefault();
    const email = document.getElementById('loginEmail').value.trim();
    const password = document.getElementById('loginPassword').value;
    const btn = document.getElementById('loginBtn');

    btn.disabled = true;
    btn.textContent = 'Signing in...';

    try {
        const res = await fetch(`${API_GATEWAY}/user/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ email, password })
        });

        const data = await res.json();

        if (res.ok && data.token) {
            appState.token = data.token;
            appState.user = {
                id: data.id || null,
                name: data.name,
                email: data.email,
                role: data.role
            };

            // If ID wasn't returned in legacy response, fallback to extracting or asking
            if (!appState.user.id) {
                // Default fallback ID for demo consistency
                appState.user.id = 1;
            }

            localStorage.setItem('eduassess_token', appState.token);
            localStorage.setItem('eduassess_user', JSON.stringify(appState.user));

            closeAuthModal();
            showAlert('success', `Welcome back, ${data.name}! Signed in as ${data.role}.`);
            renderAuthState();
        } else {
            showAlert('danger', data.message || 'Invalid email or password.');
        }
    } catch (e) {
        showAlert('danger', 'Failed to reach API Gateway. Make sure APIGateway is running on port 9090.');
    } finally {
        btn.disabled = false;
        btn.textContent = 'Sign In';
    }
}

async function handleRegisterSubmit(event) {
    event.preventDefault();
    const name = document.getElementById('regName').value.trim();
    const email = document.getElementById('regEmail').value.trim();
    const password = document.getElementById('regPassword').value;
    const role = document.getElementById('regRole').value;
    const btn = document.getElementById('registerBtn');

    btn.disabled = true;
    btn.textContent = 'Creating account...';

    try {
        const res = await fetch(`${API_GATEWAY}/user/createUser`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ name, email, password, role })
        });

        const data = await res.json();

        if (res.ok) {
            showAlert('success', `Account created for ${data.name}! Please sign in.`);
            showAuthModal('login');
            document.getElementById('loginEmail').value = email;
            document.getElementById('loginPassword').value = password;
        } else {
            showAlert('danger', data.message || 'Registration failed. Email may already exist.');
        }
    } catch (e) {
        showAlert('danger', 'Network error during registration: ' + e.message);
    } finally {
        btn.disabled = false;
        btn.textContent = 'Create Account';
    }
}

function handleLogout() {
    appState.token = null;
    appState.user = null;
    localStorage.removeItem('eduassess_token');
    localStorage.removeItem('eduassess_user');
    showAlert('info', 'You have been signed out.');
    renderAuthState();
}

function quickFillAndLogin(role) {
    closeQuickTestModal();
    showAuthModal('login');
    if (role === 'Admin') {
        document.getElementById('loginEmail').value = 'admin@klef.edu';
        document.getElementById('loginPassword').value = 'password123';
    } else {
        document.getElementById('loginEmail').value = 'student@klef.edu';
        document.getElementById('loginPassword').value = 'password123';
    }
}

// ==========================================
// ADMIN DASHBOARD OPERATIONS
// ==========================================
async function loadAllExams() {
    try {
        const res = await apiFetch('/exam/displayall', 'GET');
        if (res.ok) {
            const exams = await res.json();
            appState.allExams = exams;
            renderAdminExams(exams);
            updateAdminStats(exams);
            populateExamSelects(exams);
        } else {
            const err = await res.text();
            showAlert('danger', 'Failed to load exams: ' + err);
        }
    } catch (e) {
        showAlert('danger', 'Error loading exams: ' + e.message);
    }
}

function renderAdminExams(exams) {
    const tbody = document.getElementById('adminExamsTableBody');
    if (!exams || exams.length === 0) {
        tbody.innerHTML = `<tr><td colspan="6" class="text-center py-4 text-muted">No exams created yet. Click "+ Create New Exam" above.</td></tr>`;
        return;
    }

    tbody.innerHTML = exams.map(exam => `
        <tr>
            <td><strong>#${exam.examId}</strong></td>
            <td>
                <strong>${escapeHtml(exam.title)}</strong>
                <div class="text-muted small">${escapeHtml(exam.description || '')}</div>
            </td>
            <td>${exam.duration} mins</td>
            <td>${exam.totalMarks} marks</td>
            <td><span class="badge ${exam.status === 'ACTIVE' ? 'badge-success' : 'badge-warning'}">${escapeHtml(exam.status)}</span></td>
            <td>
                <button class="btn btn-secondary btn-sm" onclick="selectExamForQuestions(${exam.examId})">Questions</button>
                <button class="btn btn-outline btn-sm" onclick="selectExamForEvaluations(${exam.examId})">Results</button>
            </td>
        </tr>
    `).join('');
}

function updateAdminStats(exams) {
    document.getElementById('adminTotalExams').textContent = exams.length;
    const active = exams.filter(e => e.status === 'ACTIVE').length;
    document.getElementById('adminActiveExams').textContent = active;
}

function populateExamSelects(exams) {
    const s1 = document.getElementById('adminExamSelect');
    const s2 = document.getElementById('adminEvalExamSelect');
    const s3 = document.getElementById('qExamId');

    const optionsHtml = '<option value="">-- Choose Exam --</option>' + exams.map(e => `
        <option value="${e.examId}">#${e.examId} - ${escapeHtml(e.title)}</option>
    `).join('');

    if (s1) s1.innerHTML = optionsHtml;
    if (s2) s2.innerHTML = optionsHtml;
    if (s3) s3.innerHTML = optionsHtml;
}

async function handleCreateExamSubmit(event) {
    event.preventDefault();
    const title = document.getElementById('examTitle').value.trim();
    const description = document.getElementById('examDescription').value.trim();
    const duration = parseInt(document.getElementById('examDuration').value, 10);
    const totalMarks = parseInt(document.getElementById('examTotalMarks').value, 10);
    const status = document.getElementById('examStatus').value;

    const payload = {
        title,
        description,
        duration,
        totalMarks,
        status,
        createdBy: appState.user.id || 1
    };

    try {
        const res = await apiFetch('/exam/add', 'POST', payload);
        if (res.ok) {
            closeCreateExamModal();
            showAlert('success', `Exam "${title}" published successfully!`);
            loadAllExams();
        } else {
            const err = await res.text();
            showAlert('danger', 'Failed to create exam: ' + err);
        }
    } catch (e) {
        showAlert('danger', 'Network error creating exam: ' + e.message);
    }
}

async function loadQuestionsForSelectedExam() {
    const select = document.getElementById('adminExamSelect');
    const examId = select.value;
    const tbody = document.getElementById('adminQuestionsTableBody');

    if (!examId) {
        tbody.innerHTML = `<tr><td colspan="6" class="text-center py-4 text-muted">Select an exam above to view questions.</td></tr>`;
        return;
    }

    try {
        const res = await apiFetch(`/exam/${examId}/questions`, 'GET');
        if (res.ok) {
            const questions = await res.json();
            document.getElementById('adminTotalQuestions').textContent = questions.length;
            if (questions.length === 0) {
                tbody.innerHTML = `<tr><td colspan="6" class="text-center py-4 text-muted">No questions added to this exam yet. Click "+ Add Question" to add one.</td></tr>`;
                return;
            }

            tbody.innerHTML = questions.map((q, idx) => `
                <tr>
                    <td><strong>#${q.questionId || (idx + 1)}</strong></td>
                    <td>${escapeHtml(q.questionText)}</td>
                    <td class="small">
                        <div><strong>A:</strong> ${escapeHtml(q.optionA || '')}</div>
                        <div><strong>B:</strong> ${escapeHtml(q.optionB || '')}</div>
                        <div><strong>C:</strong> ${escapeHtml(q.optionC || '')}</div>
                        <div><strong>D:</strong> ${escapeHtml(q.optionD || '')}</div>
                    </td>
                    <td><span class="badge badge-primary">Key: Option ${escapeHtml(q.correctOption || 'N/A')}</span></td>
                    <td><strong>${q.marks}</strong> pts</td>
                    <td>
                        <button class="btn btn-outline btn-sm text-danger" onclick="deleteQuestion(${q.questionId})">Delete</button>
                    </td>
                </tr>
            `).join('');
        }
    } catch (e) {
        showAlert('danger', 'Error loading questions: ' + e.message);
    }
}

async function handleAddQuestionSubmit(event) {
    event.preventDefault();
    const examId = document.getElementById('qExamId').value;
    const questionText = document.getElementById('qText').value.trim();
    const optionA = document.getElementById('qOptA').value.trim();
    const optionB = document.getElementById('qOptB').value.trim();
    const optionC = document.getElementById('qOptC').value.trim();
    const optionD = document.getElementById('qOptD').value.trim();
    const correctOption = document.getElementById('qCorrect').value;
    const marks = parseInt(document.getElementById('qMarks').value, 10);

    const payload = {
        questionText,
        optionA,
        optionB,
        optionC,
        optionD,
        correctOption,
        marks
    };

    try {
        const res = await apiFetch(`/exam/${examId}/questions/add`, 'POST', payload);
        if (res.ok) {
            closeAddQuestionModal();
            showAlert('success', 'Question added to exam successfully!');
            document.getElementById('adminExamSelect').value = examId;
            loadQuestionsForSelectedExam();
        } else {
            const err = await res.text();
            showAlert('danger', 'Failed to add question: ' + err);
        }
    } catch (e) {
        showAlert('danger', 'Error adding question: ' + e.message);
    }
}

async function deleteQuestion(questionId) {
    if (!confirm('Are you sure you want to delete this question?')) return;
    try {
        const res = await apiFetch(`/exam/questions/delete/${questionId}`, 'DELETE');
        if (res.ok) {
            showAlert('success', 'Question deleted.');
            loadQuestionsForSelectedExam();
        } else {
            showAlert('danger', 'Failed to delete question.');
        }
    } catch (e) {
        showAlert('danger', 'Error deleting question: ' + e.message);
    }
}

async function loadEvaluationsForExam() {
    const examId = document.getElementById('adminEvalExamSelect').value;
    const tbody = document.getElementById('adminEvaluationsTableBody');

    if (!examId) {
        tbody.innerHTML = `<tr><td colspan="8" class="text-center py-4 text-muted">Select an exam to view evaluated submissions.</td></tr>`;
        return;
    }

    try {
        const res = await apiFetch(`/api/evaluations/exam/${examId}`, 'GET');
        if (res.ok) {
            const evals = await res.json();
            document.getElementById('adminTotalSubmissions').textContent = evals.length;
            if (evals.length === 0) {
                tbody.innerHTML = `<tr><td colspan="8" class="text-center py-4 text-muted">No evaluations found for Exam #${examId}.</td></tr>`;
                return;
            }

            tbody.innerHTML = evals.map(ev => `
                <tr>
                    <td><strong>#${ev.id}</strong></td>
                    <td>#${ev.submissionId}</td>
                    <td>Student #${ev.studentId}</td>
                    <td>Exam #${ev.examId}</td>
                    <td><strong>${ev.totalScore}</strong> / ${ev.maxScore}</td>
                    <td><span class="badge badge-success">${escapeHtml(ev.status)}</span></td>
                    <td class="small">${escapeHtml(ev.remarks || '')}</td>
                    <td class="small text-muted">${formatDate(ev.evaluatedAt)}</td>
                </tr>
            `).join('');
        }
    } catch (e) {
        showAlert('danger', 'Error loading evaluations: ' + e.message);
    }
}

function selectExamForQuestions(examId) {
    switchAdminTab('questionsTab');
    document.getElementById('adminExamSelect').value = examId;
    loadQuestionsForSelectedExam();
}

function selectExamForEvaluations(examId) {
    switchAdminTab('evaluationsTab');
    document.getElementById('adminEvalExamSelect').value = examId;
    loadEvaluationsForExam();
}

function switchAdminTab(tabId) {
    document.querySelectorAll('#adminDashboard .tab-btn').forEach(b => b.classList.remove('active'));
    document.querySelectorAll('#adminDashboard .tab-pane').forEach(p => p.classList.add('d-none'));

    const tabBtn = Array.from(document.querySelectorAll('#adminDashboard .tab-btn')).find(b => b.getAttribute('onclick').includes(tabId));
    if (tabBtn) tabBtn.classList.add('active');

    const pane = document.getElementById(tabId);
    if (pane) pane.classList.remove('d-none');
}

// ==========================================
// STUDENT EXAMINATION FLOW
// ==========================================
async function loadStudentExams() {
    try {
        const res = await apiFetch('/exam/displayall', 'GET');
        if (res.ok) {
            const exams = await res.json();
            renderStudentExams(exams);
        }
    } catch (e) {
        showAlert('danger', 'Error fetching available exams: ' + e.message);
    }
}

function renderStudentExams(exams) {
    const grid = document.getElementById('studentExamsGrid');
    if (!exams || exams.length === 0) {
        grid.innerHTML = `<div class="card p-4 text-center text-muted">No active examinations available at the moment.</div>`;
        return;
    }

    grid.innerHTML = exams.map(exam => `
        <div class="exam-card">
            <div>
                <span class="badge ${exam.status === 'ACTIVE' ? 'badge-success' : 'badge-warning'} mb-2">${escapeHtml(exam.status)}</span>
                <h3 class="exam-card-title">${escapeHtml(exam.title)}</h3>
                <p class="text-muted small">${escapeHtml(exam.description || 'Comprehensive evaluation paper.')}</p>
                <div class="exam-card-meta">
                    <span>⏱️ ${exam.duration} Minutes</span>
                    <span>🎯 ${exam.totalMarks} Total Marks</span>
                </div>
            </div>
            <div>
                <button class="btn btn-primary btn-block" onclick="startExamAttempt(${exam.examId})">
                    🚀 Take Examination
                </button>
            </div>
        </div>
    `).join('');
}

async function startExamAttempt(examId) {
    if (!confirm('Ready to begin? The timer will start immediately once the exam loads.')) return;

    try {
        // 1. Fetch Exam paper questions
        const paperRes = await apiFetch(`/exam/${examId}/paper`, 'GET');
        if (!paperRes.ok) {
            showAlert('danger', 'Failed to retrieve exam paper. Exam may not have questions.');
            return;
        }
        const questions = await paperRes.json();
        if (questions.length === 0) {
            showAlert('warning', 'This exam does not have any questions added yet.');
            return;
        }

        // 2. Start attempt in SubmissionService
        const subRes = await apiFetch('/api/submissions/start', 'POST', {
            studentId: appState.user.id || 1,
            examId: examId
        });

        if (!subRes.ok) {
            const err = await subRes.text();
            showAlert('danger', 'Failed to start exam submission: ' + err);
            return;
        }

        const submission = await subRes.json();
        appState.currentSubmissionId = submission.id;
        appState.currentExam = appState.allExams.find(e => e.examId === examId) || { examId, title: 'Exam #' + examId, duration: 60 };
        appState.studentAnswers = {};

        // 3. Switch to Live Exam View
        showLiveExamView(appState.currentExam, questions);

    } catch (e) {
        showAlert('danger', 'Error starting exam: ' + e.message);
    }
}

function showLiveExamView(exam, questions) {
    document.getElementById('studentPortal').classList.add('d-none');
    document.getElementById('examLiveSection').classList.remove('d-none');

    document.getElementById('liveExamTitle').textContent = exam.title;
    document.getElementById('liveExamDetails').textContent = `Duration: ${exam.duration} mins | Questions: ${questions.length}`;

    // Timer setup
    appState.examTimeRemaining = (exam.duration || 60) * 60;
    updateTimerDisplay();
    clearInterval(appState.examTimer);
    appState.examTimer = setInterval(() => {
        appState.examTimeRemaining--;
        updateTimerDisplay();
        if (appState.examTimeRemaining <= 0) {
            clearInterval(appState.examTimer);
            showAlert('warning', 'Time is up! Submitting your answers automatically.');
            confirmAndSubmitExam();
        }
    }, 1000);

    // Render questions
    const container = document.getElementById('liveQuestionsContainer');
    container.innerHTML = questions.map((q, idx) => `
        <div class="question-card" id="qCard_${q.questionId}">
            <div class="question-header">
                <span class="question-num">Question ${idx + 1} of ${questions.length}</span>
                <span class="question-marks">${q.marks} Marks</span>
            </div>
            <div class="question-title">${escapeHtml(q.questionText)}</div>
            <div class="options-list">
                <label class="option-item" onclick="selectStudentOption(${q.questionId}, 'A', this)">
                    <input type="radio" name="question_${q.questionId}" value="A">
                    <span><strong>A.</strong> ${escapeHtml(q.optionA || '')}</span>
                </label>
                <label class="option-item" onclick="selectStudentOption(${q.questionId}, 'B', this)">
                    <input type="radio" name="question_${q.questionId}" value="B">
                    <span><strong>B.</strong> ${escapeHtml(q.optionB || '')}</span>
                </label>
                <label class="option-item" onclick="selectStudentOption(${q.questionId}, 'C', this)">
                    <input type="radio" name="question_${q.questionId}" value="C">
                    <span><strong>C.</strong> ${escapeHtml(q.optionC || '')}</span>
                </label>
                <label class="option-item" onclick="selectStudentOption(${q.questionId}, 'D', this)">
                    <input type="radio" name="question_${q.questionId}" value="D">
                    <span><strong>D.</strong> ${escapeHtml(q.optionD || '')}</span>
                </label>
            </div>
        </div>
    `).join('');

    updateProgressDisplay(questions.length);
}

function selectStudentOption(questionId, option, labelElement) {
    appState.studentAnswers[questionId] = option;

    // Highlight selected radio label
    const card = document.getElementById(`qCard_${questionId}`);
    if (card) {
        card.querySelectorAll('.option-item').forEach(el => el.classList.remove('selected'));
        labelElement.classList.add('selected');
        const radio = labelElement.querySelector('input[type="radio"]');
        if (radio) radio.checked = true;
    }

    const totalQuestions = document.querySelectorAll('.question-card').length;
    updateProgressDisplay(totalQuestions);
}

function updateProgressDisplay(totalQuestions) {
    const answered = Object.keys(appState.studentAnswers).length;
    const pct = totalQuestions > 0 ? (answered / totalQuestions) * 100 : 0;

    const bar = document.getElementById('examProgressBar');
    if (bar) bar.style.width = `${pct}%`;

    const text = document.getElementById('answeredCountText');
    if (text) text.textContent = `Answered ${answered} of ${totalQuestions} questions (${Math.round(pct)}%)`;
}

function updateTimerDisplay() {
    const minutes = Math.floor(appState.examTimeRemaining / 60);
    const seconds = appState.examTimeRemaining % 60;
    const display = document.getElementById('liveTimerDisplay');
    if (display) {
        display.textContent = `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;
    }
}

async function confirmAndSubmitExam() {
    if (!confirm('Are you ready to submit your exam attempt? The evaluation service will auto-grade your answers.')) {
        return;
    }

    clearInterval(appState.examTimer);

    try {
        // Step 1: Submit attempt in SubmissionService
        await apiFetch(`/api/submissions/${appState.currentSubmissionId}/submit`, 'PUT');

        // Step 2: Format answers payload
        const answersList = Object.entries(appState.studentAnswers).map(([qId, opt]) => ({
            questionId: parseInt(qId, 10),
            selectedOption: opt
        }));

        const autoEvalPayload = {
            submissionId: appState.currentSubmissionId,
            studentId: appState.user.id || 1,
            examId: appState.currentExam.examId,
            answers: answersList
        };

        // Step 3: Trigger Automated Grading in EvaluationService
        const evalRes = await apiFetch('/api/evaluations/auto', 'POST', autoEvalPayload);

        if (evalRes.ok) {
            const evalData = await evalRes.json();
            showScoreCard(evalData);
        } else {
            const err = await evalRes.text();
            showAlert('warning', 'Submission completed, but auto-evaluation reported: ' + err);
            exitLiveExam();
        }
    } catch (e) {
        showAlert('danger', 'Error submitting exam: ' + e.message);
        exitLiveExam();
    }
}

function showScoreCard(evalData) {
    exitLiveExam();

    const pct = evalData.maxScore > 0 ? Math.round((evalData.totalScore / evalData.maxScore) * 100) : 0;
    document.getElementById('scorePercentageBadge').textContent = `${pct}%`;
    document.getElementById('scoreTotalText').textContent = `Score: ${evalData.totalScore} / ${evalData.maxScore}`;
    document.getElementById('scoreRemarksText').textContent = evalData.remarks || 'Grading completed.';
    document.getElementById('scoreSubId').textContent = '#' + evalData.submissionId;
    document.getElementById('scoreStudentId').textContent = '#' + evalData.studentId;
    document.getElementById('scoreExamId').textContent = '#' + evalData.examId;

    document.getElementById('scoreCardModal').classList.remove('d-none');
    loadStudentHistory();
}

function closeScoreCardModal() {
    document.getElementById('scoreCardModal').classList.add('d-none');
}

function cancelExamAttempt() {
    if (!confirm('Are you sure you want to cancel? Any unsaved answers will be discarded.')) return;
    clearInterval(appState.examTimer);
    exitLiveExam();
}

function exitLiveExam() {
    document.getElementById('examLiveSection').classList.add('d-none');
    document.getElementById('studentPortal').classList.remove('d-none');
    appState.studentAnswers = {};
    appState.currentExam = null;
    appState.currentSubmissionId = null;
}

async function loadStudentHistory() {
    if (!appState.user || !appState.user.id) return;
    try {
        const res = await apiFetch(`/api/evaluations/student/${appState.user.id}`, 'GET');
        if (res.ok) {
            const history = await res.json();
            renderStudentHistory(history);
        }
    } catch (e) {
        console.warn('Error loading student history:', e);
    }
}

function renderStudentHistory(history) {
    const tbody = document.getElementById('studentHistoryTableBody');
    if (!history || history.length === 0) {
        tbody.innerHTML = `<tr><td colspan="8" class="text-center py-4 text-muted">No past examination records found. Take an exam to see your scores here.</td></tr>`;
        return;
    }

    tbody.innerHTML = history.map(ev => {
        const pct = ev.maxScore > 0 ? ((ev.totalScore / ev.maxScore) * 100).toFixed(1) : 0;
        return `
            <tr>
                <td><strong>#${ev.id}</strong></td>
                <td>Exam #${ev.examId}</td>
                <td>Submission #${ev.submissionId}</td>
                <td><strong class="text-primary">${ev.totalScore}</strong></td>
                <td>${ev.maxScore}</td>
                <td><span class="badge ${pct >= 50 ? 'badge-success' : 'badge-danger'}">${pct}%</span></td>
                <td class="small">${escapeHtml(ev.remarks || '')}</td>
                <td class="small text-muted">${formatDate(ev.evaluatedAt)}</td>
            </tr>
        `;
    }).join('');
}

function switchStudentTab(tabId) {
    document.querySelectorAll('#studentPortal .tab-btn').forEach(b => b.classList.remove('active'));
    document.querySelectorAll('#studentPortal .tab-pane').forEach(p => p.classList.add('d-none'));

    const tabBtn = Array.from(document.querySelectorAll('#studentPortal .tab-btn')).find(b => b.getAttribute('onclick').includes(tabId));
    if (tabBtn) tabBtn.classList.add('active');

    const pane = document.getElementById(tabId);
    if (pane) pane.classList.remove('d-none');
}

// ==========================================
// HTTP API HELPER WITH JWT
// ==========================================
async function apiFetch(endpoint, method = 'GET', body = null) {
    const headers = {};
    if (body) {
        headers['Content-Type'] = 'application/json';
    }
    if (appState.token) {
        headers['Authorization'] = `Bearer ${appState.token}`;
    }

    const options = {
        method,
        headers
    };
    if (body) {
        options.body = JSON.stringify(body);
    }

    return fetch(`${API_GATEWAY}${endpoint}`, options);
}

// ==========================================
// MODALS & UI HELPERS
// ==========================================
function showAuthModal(mode) {
    document.getElementById('authModal').classList.remove('d-none');
    if (mode === 'register') {
        document.getElementById('authModalTitle').textContent = 'Create an Account';
        document.getElementById('loginForm').classList.add('d-none');
        document.getElementById('registerForm').classList.remove('d-none');
    } else {
        document.getElementById('authModalTitle').textContent = 'Sign In to EduAssess';
        document.getElementById('loginForm').classList.remove('d-none');
        document.getElementById('registerForm').classList.add('d-none');
    }
}

function closeAuthModal() {
    document.getElementById('authModal').classList.add('d-none');
}

function showQuickTestModal() {
    document.getElementById('quickTestModal').classList.remove('d-none');
}

function closeQuickTestModal() {
    document.getElementById('quickTestModal').classList.add('d-none');
}

function showAiExamModal() {
    document.getElementById('aiExamModal').classList.remove('d-none');
}

function closeAiExamModal() {
    document.getElementById('aiExamModal').classList.add('d-none');
}

async function handleAiGenerateExamSubmit(event) {
    event.preventDefault();
    const topic = document.getElementById('aiTopic').value.trim();
    const numberOfQuestions = parseInt(document.getElementById('aiNumQuestions').value, 10);
    const difficulty = document.getElementById('aiDifficulty').value;
    const durationMinutes = parseInt(document.getElementById('aiDuration').value, 10);
    const totalMarks = parseInt(document.getElementById('aiTotalMarks').value, 10);
    const apiKey = document.getElementById('aiApiKey').value.trim();

    const payload = {
        topic,
        numberOfQuestions,
        difficulty,
        durationMinutes,
        totalMarks,
        apiKey: apiKey || null,
        autoPublish: true
    };

    const submitBtn = document.getElementById('aiSubmitBtn');
    const loading = document.getElementById('aiLoadingIndicator');

    try {
        submitBtn.disabled = true;
        loading.classList.remove('d-none');

        const res = await apiFetch('/api/ai/generate-exam', 'POST', payload);
        if (res.ok) {
            const data = await res.json();
            closeAiExamModal();
            showAlert('success', `✨ AI Exam generated and published! Exam #${data.examId || 'Created'} with ${data.questions ? data.questions.length : numberOfQuestions} questions.`);
            loadAllExams();
        } else {
            const err = await res.text();
            showAlert('danger', 'AI Generation Failed: ' + err);
        }
    } catch (e) {
        showAlert('danger', 'Error calling AI service: ' + e.message);
    } finally {
        submitBtn.disabled = false;
        loading.classList.add('d-none');
    }
}

function showCreateExamModal() {
    document.getElementById('createExamModal').classList.remove('d-none');
}

function closeCreateExamModal() {
    document.getElementById('createExamModal').classList.add('d-none');
}

function showAddQuestionModal() {
    const selected = document.getElementById('adminExamSelect').value;
    if (selected) {
        document.getElementById('qExamId').value = selected;
    }
    document.getElementById('addQuestionModal').classList.remove('d-none');
}

function closeAddQuestionModal() {
    document.getElementById('addQuestionModal').classList.add('d-none');
}

function showAlert(type, message) {
    const alert = document.getElementById('globalAlert');
    alert.className = `alert alert-${type}`;
    alert.querySelector('.alert-msg').textContent = message;
    alert.classList.remove('d-none');
    setTimeout(() => {
        alert.classList.add('d-none');
    }, 6000);
}

function hideAlert() {
    document.getElementById('globalAlert').classList.add('d-none');
}

function escapeHtml(str) {
    if (!str) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#039;');
}

function formatDate(dateStr) {
    if (!dateStr) return 'N/A';
    try {
        const d = new Date(dateStr);
        return d.toLocaleDateString() + ' ' + d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    } catch (_) {
        return dateStr;
    }
}
