/**
 * EduAssess Frontend Application
 * Interacts with Spring Cloud API Gateway (http://localhost:9090)
 */

// Local dev (python -m http.server 3000) talks to the gateway directly.
// In Docker/EC2, nginx serves this page and proxies the API on the same origin, so paths stay relative.
const API_GATEWAY = location.port === '3000' ? 'http://localhost:9090' : '';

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

function setGatewayStatus(state, label) {
    document.querySelectorAll('#gatewayStatus, #gatewayStatusAuth').forEach(el => {
        el.querySelector('.status-dot').className = `status-dot ${state}`;
        el.querySelector('span:last-child').textContent = label;
    });
}

async function checkGatewayHealth() {
    try {
        const response = await fetch(`${API_GATEWAY}/actuator/health`, { method: 'GET' });
        setGatewayStatus(response.ok ? 'online' : 'offline', response.ok ? 'Gateway online' : 'Gateway returned an error');
    } catch (e) {
        // Fallback check to public /exam/
        try {
            const fb = await fetch(`${API_GATEWAY}/exam/`, { method: 'GET' });
            if (fb.ok) {
                setGatewayStatus('online', 'Gateway online');
                return;
            }
        } catch (_) {}
        setGatewayStatus('offline', 'Gateway offline: start APIGateway on port 9090');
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
            <div class="user-chip">
                <b>${escapeHtml(appState.user.name)}</b>
                <span>${appState.user.role === 'Admin' ? 'Instructor' : 'Student'}</span>
            </div>
            <button class="btn btn-ghost btn-sm" onclick="handleLogout()"><svg class="icon"><use href="#i-out"/></svg>Sign out</button>
        `;
        document.getElementById('topbar').classList.remove('d-none');
        document.body.classList.remove('auth-mode');

        guestHero.classList.add('d-none');
        examLive.classList.add('d-none');

        if (appState.user.role === 'Admin') {
            adminDash.classList.remove('d-none');
            studentPortal.classList.add('d-none');
            loadAllExams();
        } else {
            studentPortal.classList.remove('d-none');
            adminDash.classList.add('d-none');
            document.getElementById('studentGreeting').textContent = `Hello, ${appState.user.name.split(' ')[0]}`;
            loadStudentExams();
            loadStudentHistory();
        }
    } else {
        // Guest: the sign-in page is the front door
        navAuth.innerHTML = '';
        document.getElementById('topbar').classList.add('d-none');
        document.body.classList.add('auth-mode');
        showAuthModal('login');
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

    const errEl = document.getElementById('loginError');
    if (!email || !password) {
        showFormError(errEl, 'Enter your email and password.');
        return;
    }
    hideFormError(errEl);
    btn.disabled = true;
    btn.textContent = 'Signing in…';

    try {
        const res = await fetch(`${API_GATEWAY}/user/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ email, password })
        });

        const data = await res.json().catch(() => ({}));

        if (res.ok && data.token) {
            appState.token = data.token;
            appState.user = {
                id: data.id || null,
                name: data.name,
                email: data.email,
                role: data.role
            };


            localStorage.setItem('eduassess_token', appState.token);
            localStorage.setItem('eduassess_user', JSON.stringify(appState.user));

            document.getElementById('loginPassword').value = '';
            hideAlert();
            renderAuthState();
        } else {
            showFormError(errEl, res.status === 401 || res.status === 403
                ? 'That email and password don\'t match an account. Check them and try again.'
                : (data.message || 'Sign-in failed. Try again.'));
        }
    } catch (e) {
        showFormError(errEl, 'Can\'t reach the server. Make sure the API Gateway is running on port 9090.');
    } finally {
        btn.disabled = false;
        btn.textContent = 'Sign in';
    }
}

async function handleRegisterSubmit(event) {
    event.preventDefault();
    const name = document.getElementById('regName').value.trim();
    const email = document.getElementById('regEmail').value.trim();
    const password = document.getElementById('regPassword').value;
    const role = document.getElementById('regRole').value;
    const btn = document.getElementById('registerBtn');

    const errEl = document.getElementById('registerError');
    if (!name || !email || password.length < 6) {
        showFormError(errEl, password.length < 6 && name && email ? 'Password needs at least 6 characters.' : 'Fill in your name, email and password.');
        return;
    }
    hideFormError(errEl);
    btn.disabled = true;
    btn.textContent = 'Creating account…';

    try {
        const res = await fetch(`${API_GATEWAY}/user/createUser`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ name, email, password, role })
        });

        const data = await res.json().catch(() => ({}));

        if (res.ok) {
            showAuthModal('login');
            document.getElementById('loginEmail').value = email;
            document.getElementById('loginPassword').focus();
            showAlert('success', `Account created for ${data.name}. Sign in to continue.`);
        } else if (res.status === 409) {
            showFormError(errEl, 'An account with this email already exists. Sign in instead.');
        } else {
            const firstFieldError = data && !data.message ? Object.values(data)[0] : null;
            showFormError(errEl, data.message || firstFieldError || 'Couldn\'t create the account. Check the details and try again.');
        }
    } catch (e) {
        showFormError(errEl, 'Can\'t reach the server. Make sure the API Gateway is running on port 9090.');
    } finally {
        btn.disabled = false;
        btn.textContent = 'Create account';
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
        tbody.innerHTML = `<tr><td colspan="6" class="empty">No exams yet. Use <b>New exam</b> to create the first one.</td></tr>`;
        return;
    }

    tbody.innerHTML = exams.map(exam => `
        <tr>
            <td class="num">${exam.examId}</td>
            <td><b>${escapeHtml(exam.title)}</b><span class="sub">${escapeHtml(exam.description || '')}</span></td>
            <td class="num">${exam.duration} min</td>
            <td class="num">${exam.totalMarks}</td>
            <td>${statusTag(exam.status)}</td>
            <td class="actions">
                <button class="btn btn-secondary btn-sm" onclick="selectExamForQuestions(${exam.examId})">Questions</button>
                <button class="btn btn-secondary btn-sm" onclick="selectExamForEvaluations(${exam.examId})">Evaluations</button>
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

    const optionsHtml = '<option value="">Choose an exam</option>' + exams.map(e => `
        <option value="${e.examId}">${escapeHtml(e.title)} (#${e.examId})</option>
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
        createdBy: appState.user.id
    };

    try {
        const res = await apiFetch('/exam/add', 'POST', payload);
        if (res.ok) {
            closeCreateExamModal();
            document.getElementById('createExamForm').reset();
            showAlert('success', `Exam "${title}" created.`);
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
        tbody.innerHTML = `<tr><td colspan="5" class="empty">Choose an exam to see its questions.</td></tr>`;
        return;
    }

    try {
        const res = await apiFetch(`/exam/${examId}/questions`, 'GET');
        if (res.ok) {
            const questions = await res.json();
            document.getElementById('adminTotalQuestions').textContent = questions.length;
            if (questions.length === 0) {
                tbody.innerHTML = `<tr><td colspan="5" class="empty">This exam has no questions yet. Use <b>Add question</b> to write the first one.</td></tr>`;
                return;
            }

            tbody.innerHTML = questions.map((q, idx) => `
                <tr>
                    <td class="num">${q.questionId || (idx + 1)}</td>
                    <td>${escapeHtml(q.questionText)}</td>
                    <td><div class="opts">
                        <b>A</b><span>${escapeHtml(q.optionA || '')}</span>
                        <b>B</b><span>${escapeHtml(q.optionB || '')}</span>
                        <b>C</b><span>${escapeHtml(q.optionC || '')}</span>
                        <b>D</b><span>${escapeHtml(q.optionD || '')}</span>
                    </div></td>
                    <td class="num">${q.marks}</td>
                    <td class="actions"><button class="btn btn-danger-text btn-sm" onclick="deleteQuestion(${q.questionId})">Delete</button></td>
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
            ['qText', 'qOptA', 'qOptB', 'qOptC', 'qOptD'].forEach(id => { document.getElementById(id).value = ''; });
            showAlert('success', 'Question added.');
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
        tbody.innerHTML = `<tr><td colspan="7" class="empty">Choose an exam to see its graded submissions.</td></tr>`;
        return;
    }

    try {
        const res = await apiFetch(`/api/evaluations/exam/${examId}`, 'GET');
        if (res.ok) {
            const evals = await res.json();
            document.getElementById('adminTotalSubmissions').textContent = evals.length;
            if (evals.length === 0) {
                tbody.innerHTML = `<tr><td colspan="7" class="empty">No one has submitted this exam yet.</td></tr>`;
                return;
            }

            tbody.innerHTML = evals.map(ev => `
                <tr>
                    <td class="num">${ev.id}</td>
                    <td class="num">${ev.submissionId}</td>
                    <td class="num">${ev.studentId}</td>
                    <td class="num"><b>${ev.totalScore}</b> / ${ev.maxScore}</td>
                    <td>${statusTag(ev.status)}</td>
                    <td>${escapeHtml(ev.remarks || '')}</td>
                    <td class="muted">${formatDate(ev.evaluatedAt)}</td>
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
            appState.allExams = exams; // so the live exam knows its title and duration
            renderStudentExams(exams);
        }
    } catch (e) {
        showAlert('danger', 'Error fetching available exams: ' + e.message);
    }
}

function renderStudentExams(exams) {
    const grid = document.getElementById('studentExamsGrid');
    if (!exams || exams.length === 0) {
        grid.innerHTML = `<li class="empty">No exams are open right now. Check back when your instructor publishes one.</li>`;
        return;
    }

    grid.innerHTML = exams.map(exam => `
        <li class="exam-row">
            <div>
                <h3>${escapeHtml(exam.title)}${exam.status !== 'ACTIVE' ? statusTag(exam.status) : ''}</h3>
                <p>${escapeHtml(exam.description || '')}</p>
            </div>
            <div class="exam-facts">
                <span><b>${exam.duration}</b>minutes</span>
                <span><b>${exam.totalMarks}</b>marks</span>
            </div>
            ${exam.status === 'ACTIVE'
                ? `<button class="btn btn-primary" onclick="startExamAttempt(${exam.examId})">Start exam</button>`
                : `<button class="btn btn-secondary" disabled title="Your instructor hasn't opened this exam yet">Not open yet</button>`}
        </li>
    `).join('');
}

async function startExamAttempt(examId) {
    if (!confirm('Ready to begin? The timer will start immediately once the exam loads.')) return;

    try {
        // 1. Fetch Exam paper questions
        const paperRes = await apiFetch(`/exam/${examId}/paper`, 'GET');
        if (!paperRes.ok) {
            showAlert('danger', 'Couldn\'t open this exam paper. Try again, or ask your instructor.');
            return;
        }
        const questions = await paperRes.json();
        if (questions.length === 0) {
            showAlert('info', 'This exam has no questions yet, so it can\'t be started.');
            return;
        }

        // 2. Start attempt in SubmissionService
        const subRes = await apiFetch('/api/submissions/start', 'POST', {
            studentId: appState.user.id,
            examId: examId
        });

        if (!subRes.ok) {
            const err = await subRes.text();
            showAlert('danger', 'Couldn\'t start the attempt: ' + err);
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
    document.body.classList.add('exam-mode'); // only the question and the timer compete

    document.getElementById('liveExamTitle').textContent = exam.title;
    document.getElementById('liveExamDetails').textContent = `${questions.length} questions · ${exam.duration} minutes`;
    window.scrollTo(0, 0);

    // Timer setup
    appState.examTimeRemaining = (exam.duration || 60) * 60;
    updateTimerDisplay();
    clearInterval(appState.examTimer);
    appState.examTimer = setInterval(() => {
        appState.examTimeRemaining--;
        updateTimerDisplay();
        if (appState.examTimeRemaining <= 0) {
            clearInterval(appState.examTimer);
            showAlert('info', 'Time is up. Submitting your answers now.');
            confirmAndSubmitExam(true);
        }
    }, 1000);

    // Render questions
    const container = document.getElementById('liveQuestionsContainer');
    container.innerHTML = questions.map(q => `
        <li class="question question-card" id="qCard_${q.questionId}">
            <div class="question-meta">${q.marks} ${q.marks === 1 ? 'mark' : 'marks'}</div>
            <h2 id="qText_${q.questionId}">${escapeHtml(q.questionText)}</h2>
            <fieldset class="options" aria-labelledby="qText_${q.questionId}">
                ${['A', 'B', 'C', 'D'].map(letter => `
                <label class="option option-item">
                    <input type="radio" name="question_${q.questionId}" value="${letter}" onchange="selectStudentOption(${q.questionId}, '${letter}', this.closest('label'))">
                    <span class="option-letter">${letter}</span>
                    <span>${escapeHtml(q['option' + letter] || '')}</span>
                </label>`).join('')}
            </fieldset>
        </li>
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
        card.classList.add('answered');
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
    if (text) text.textContent = `${answered} of ${totalQuestions} answered`;
}

function updateTimerDisplay() {
    const minutes = Math.floor(appState.examTimeRemaining / 60);
    const seconds = appState.examTimeRemaining % 60;
    const display = document.getElementById('liveTimerDisplay');
    if (display) {
        display.textContent = `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;
    }
    const box = document.getElementById('liveTimer');
    if (box) {
        box.classList.add('running');
        box.classList.toggle('low', appState.examTimeRemaining <= 300);
    }
}

async function confirmAndSubmitExam(timeUp = false) {
    const total = document.querySelectorAll('.question-card').length;
    const unanswered = total - Object.keys(appState.studentAnswers).length;
    const prompt = unanswered > 0
        ? `${unanswered} of ${total} questions are unanswered and will score zero. Submit anyway?`
        : 'Submit your answers for grading? You can\'t change them afterwards.';
    if (!timeUp && !confirm(prompt)) {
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
            studentId: appState.user.id,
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
            showAlert('danger', 'Your answers were submitted, but grading failed: ' + err);
            exitLiveExam();
        }
    } catch (e) {
        showAlert('danger', 'Couldn\'t submit the exam: ' + e.message);
        exitLiveExam();
    }
}

function showScoreCard(evalData) {
    exitLiveExam();

    const pct = evalData.maxScore > 0 ? Math.round((evalData.totalScore / evalData.maxScore) * 100) : 0;
    document.getElementById('scorePercentageBadge').textContent = `${pct}%`;
    document.getElementById('scoreTotalText').textContent = `${evalData.totalScore} / ${evalData.maxScore} marks`;
    document.getElementById('scoreRemarksText').textContent = evalData.remarks || '';
    document.getElementById('scoreSubId').textContent = '#' + evalData.submissionId;
    document.getElementById('scoreStudentId').textContent = '#' + evalData.studentId;
    document.getElementById('scoreExamId').textContent = '#' + evalData.examId;

    document.getElementById('scoreCardModal').classList.remove('d-none');
    loadStudentHistory().then(history => {
        const earlier = (history || []).filter(ev => ev.id !== evalData.id);
        plotScores(document.getElementById('resultSvg'), [...earlier, evalData], 140);
    });
}

function closeScoreCardModal() {
    document.getElementById('scoreCardModal').classList.add('d-none');
}

function cancelExamAttempt() {
    if (!confirm('Leave this exam? Your answers will be discarded and the attempt stays unsubmitted.')) return;
    clearInterval(appState.examTimer);
    exitLiveExam();
}

function exitLiveExam() {
    document.getElementById('examLiveSection').classList.add('d-none');
    document.body.classList.remove('exam-mode');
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
            return history;
        }
    } catch (e) {
        console.warn('Error loading student history:', e);
    }
}

function renderStudentHistory(history) {
    const tbody = document.getElementById('studentHistoryTableBody');
    if (!history || history.length === 0) {
        tbody.innerHTML = `<tr><td colspan="5" class="empty">No results yet. Finish an exam and your score appears here.</td></tr>`;
        plotScores(document.getElementById('historySvg'), [], 220);
        return;
    }
    plotScores(document.getElementById('historySvg'), history, 220);

    tbody.innerHTML = history.map(ev => {
        const pct = ev.maxScore > 0 ? ((ev.totalScore / ev.maxScore) * 100).toFixed(1) : 0;
        const exam = appState.allExams.find(e => e.examId === ev.examId);
        return `
            <tr>
                <td>${exam ? escapeHtml(exam.title) : 'Exam #' + ev.examId}</td>
                <td class="num"><b>${ev.totalScore}</b> / ${ev.maxScore}</td>
                <td class="num">${Math.round(pct)}%</td>
                <td>${escapeHtml(ev.remarks || '')}</td>
                <td class="muted">${formatDate(ev.evaluatedAt)}</td>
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
    if (tabId === 'studentHistoryTab') loadStudentHistory();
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
// Sign-in page: switch between the sign-in and create-account forms
function showAuthModal(mode) {
    const register = mode === 'register';
    document.getElementById('authModalTitle').textContent = register ? 'Create your account' : 'Sign in';
    document.getElementById('authLede').textContent = register
        ? 'Sign up to take exams and see your results.'
        : 'Use the email you registered with.';
    document.getElementById('loginForm').classList.toggle('d-none', register);
    document.getElementById('registerForm').classList.toggle('d-none', !register);
    [['tabLogin', !register], ['tabRegister', register]].forEach(([id, on]) => {
        const tab = document.getElementById(id);
        tab.classList.toggle('active', on);
        tab.setAttribute('aria-selected', String(on));
    });
    hideFormError(document.getElementById('loginError'));
    hideFormError(document.getElementById('registerError'));
}

function showFormError(el, message) {
    el.textContent = message;
    el.classList.remove('d-none');
}

function hideFormError(el) {
    if (el) el.classList.add('d-none');
}

function statusTag(status) {
    const s = String(status || '').toUpperCase();
    const cls = s === 'ACTIVE' || s === 'COMPLETED' ? 'tag-ok' : s === 'FAILED' ? 'tag-low' : 'tag-wait';
    const label = s.charAt(0) + s.slice(1).toLowerCase();
    return `<span class="tag ${cls}">${escapeHtml(label)}</span>`;
}

// Signature: scores plotted on graph ruling, oldest to newest; latest point in margin red.
function plotScores(svg, evaluations, height) {
    if (!svg) return;
    const width = Math.max(svg.clientWidth || svg.parentNode.clientWidth || 480, 240);
    const pad = { l: 40, r: 48, t: 16, b: 16 };
    const pts = (evaluations || [])
        .filter(ev => ev && ev.maxScore > 0)
        .sort((a, b) => new Date(a.evaluatedAt || 0) - new Date(b.evaluatedAt || 0))
        .map(ev => Math.round((ev.totalScore / ev.maxScore) * 100));
    const y = pct => pad.t + (1 - pct / 100) * (height - pad.t - pad.b);
    const x = i => pts.length < 2 ? pad.l + (width - pad.l - pad.r) / 2 : pad.l + i * (width - pad.l - pad.r) / (pts.length - 1);
    svg.setAttribute('viewBox', `0 0 ${width} ${height}`);
    let out = `<text class="plot-axis" x="0" y="${y(100) + 4}">100%</text><text class="plot-axis" x="0" y="${y(0) + 4}">0%</text>`
        + `<line class="plot-pass" x1="${pad.l}" x2="${width - pad.r}" y1="${y(50)}" y2="${y(50)}"/><text class="plot-axis" x="0" y="${y(50) + 4}">50%</text>`;
    if (pts.length === 0) {
        out += `<text class="plot-axis" x="${width / 2}" y="${height / 2}" text-anchor="middle">Your first score will be plotted here</text>`;
    } else {
        if (pts.length > 1) out += `<polyline class="plot-line" points="${pts.map((p, i) => `${x(i)},${y(p)}`).join(' ')}"/>`;
        out += `<g class="plot-pt">${pts.slice(0, -1).map((p, i) => `<circle cx="${x(i)}" cy="${y(p)}" r="4.5"/>`).join('')}</g>`;
        const last = pts.length - 1;
        out += `<circle class="plot-now" cx="${x(last)}" cy="${y(pts[last])}" r="6.5"/>`
            + `<text class="plot-label" x="${x(last) + 12}" y="${y(pts[last]) + 4}">${pts[last]}%</text>`;
    }
    svg.innerHTML = out;
    svg.setAttribute('aria-label', pts.length ? `Score history: ${pts.join('%, ')}%` : 'No scores yet');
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

    const payload = {
        topic,
        numberOfQuestions,
        difficulty,
        durationMinutes,
        totalMarks,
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
            document.getElementById('aiExamForm').reset();
            showAlert('success', `Exam ${data.examId ? '#' + data.examId + ' ' : ''}generated and published with ${data.questions ? data.questions.length : numberOfQuestions} questions.`);
            loadAllExams();
        } else {
            const err = await res.text();
            showAlert('danger', 'Couldn\'t generate the exam: ' + err);
        }
    } catch (e) {
        showAlert('danger', 'Can\'t reach the AI service: ' + e.message);
    } finally {
        submitBtn.disabled = false;
        loading.classList.add('d-none');
    }
}

function showInstructorModal() {
    document.getElementById('instructorModal').classList.remove('d-none');
}

function closeInstructorModal() {
    document.getElementById('instructorModal').classList.add('d-none');
}

async function handleCreateInstructorSubmit(event) {
    event.preventDefault();
    const name = document.getElementById('insName').value.trim();
    const email = document.getElementById('insEmail').value.trim();
    const password = document.getElementById('insPassword').value;
    const errEl = document.getElementById('instructorError');
    hideFormError(errEl);
    const res = await apiFetch('/user/createUser', 'POST', { name, email, password, role: 'Admin' });
    const data = await res.json().catch(() => ({}));
    if (res.ok) {
        closeInstructorModal();
        document.getElementById('instructorForm').reset();
        showAlert('success', `Instructor account created for ${data.name}.`);
    } else {
        showFormError(errEl, res.status === 409 ? 'An account with this email already exists.'
            : (data.message || Object.values(data)[0] || 'Couldn\'t create the account.'));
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
    clearTimeout(showAlert.timer);
    showAlert.timer = setTimeout(() => alert.classList.add('d-none'), 6000);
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
