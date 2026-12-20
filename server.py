#!/usr/bin/env python3
import json
import os
import sys
import time
import urllib.parse
from http.server import HTTPServer, BaseHTTPRequestHandler

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
DATA_FILE = os.path.join(BASE_DIR, "data", "web_responses.json")
APK_FILE = os.path.join(BASE_DIR, ".build-outputs", "app-debug.apk")

QUESTIONS = [
    # Section B: Behavior and Personality
    {"id": 3, "section": "B", "sectionTitle": "Section B: Behavior and Personality", "text": "Did I treat you respectfully?"},
    {"id": 4, "section": "B", "sectionTitle": "Section B: Behavior and Personality", "text": "Was my behavior polite with everyone?"},
    {"id": 5, "section": "B", "sectionTitle": "Section B: Behavior and Personality", "text": "Did I listen to your problems?"},
    {"id": 6, "section": "B", "sectionTitle": "Section B: Behavior and Personality", "text": "Was I approachable when you needed help?"},
    {"id": 7, "section": "B", "sectionTitle": "Section B: Behavior and Personality", "text": "Did I remain calm during disagreements?"},

    # Section C: Leadership and Responsibilities
    {"id": 8, "section": "C", "sectionTitle": "Section C: Leadership and Responsibilities", "text": "Did I communicate class announcements on time?"},
    {"id": 9, "section": "C", "sectionTitle": "Section C: Leadership and Responsibilities", "text": "Did I represent students' concerns properly?"},
    {"id": 10, "section": "C", "sectionTitle": "Section C: Leadership and Responsibilities", "text": "Did I fulfill my responsibilities as CR?"},
    {"id": 11, "section": "C", "sectionTitle": "Section C: Leadership and Responsibilities", "text": "Did I cooperate with classmates?"},
    {"id": 12, "section": "C", "sectionTitle": "Section C: Leadership and Responsibilities", "text": "Did I treat everyone fairly?"},
    {"id": 13, "section": "C", "sectionTitle": "Section C: Leadership and Responsibilities", "text": "Did I avoid favoritism?"},
    {"id": 14, "section": "C", "sectionTitle": "Section C: Leadership and Responsibilities", "text": "Did I try my best to solve class-related problems?"},

    # Section D: Overall Performance
    {"id": 15, "section": "D", "sectionTitle": "Section D: Overall Performance", "text": "Are you satisfied with my four years as CR?"},
    {"id": 16, "section": "D", "sectionTitle": "Section D: Overall Performance", "text": "Do you think I performed my duties sincerely?"},
    {"id": 17, "section": "D", "sectionTitle": "Section D: Overall Performance", "text": "Would you choose me as your CR again?"},
    {"id": 18, "section": "D", "sectionTitle": "Section D: Overall Performance", "text": "Do you think I made a positive contribution to our class?"}
]

RATING_LABELS = {
    1: "Poor",
    2: "Needs Improvement",
    3: "Good",
    4: "Very Good",
    5: "Excellent"
}

def load_responses():
    if not os.path.exists(DATA_FILE):
        return []
    try:
        with open(DATA_FILE, "r", encoding="utf-8") as f:
            return json.load(f)
    except Exception:
        return []

def save_responses(responses):
    os.makedirs(os.path.dirname(DATA_FILE), exist_ok=True)
    with open(DATA_FILE, "w", encoding="utf-8") as f:
        json.dump(responses, f, indent=2, ensure_ascii=False)

def generate_csv(responses):
    lines = []
    headers = ["Response_ID", "Timestamp", "Student_Name", "Roll_Number"]
    for q in QUESTIONS:
        clean_q = q["text"].replace('"', '""')
        headers.append(f'"Q{q["id"]}: {clean_q}"')
    headers.extend(['"Q19: Overall Rating (1-5)"', '"Q20: Appreciation"', '"Q21: Future Improvements"', '"Q22: Final Message"'])
    lines.append(",".join(headers))

    for idx, r in enumerate(responses):
        date_str = time.strftime('%Y-%m-%d %H:%M', time.localtime(r.get('timestamp', time.time()) / 1000 if r.get('timestamp', 0) > 1e11 else r.get('timestamp', time.time())))
        name = r.get('studentName', '').replace('"', '""')
        roll = r.get('rollNumber', '').replace('"', '""')
        apprec = r.get('appreciation', '').replace('"', '""')
        improv = r.get('improvements', '').replace('"', '""')
        final_m = r.get('finalMessage', '').replace('"', '""')
        row = [
            f"Response #{len(responses) - idx}",
            f'"{date_str}"',
            f'"{name}"',
            f'"{roll}"'
        ]
        answers = r.get('yesNoAnswers', {})
        for q in QUESTIONS:
            val = answers.get(str(q['id']))
            if val is True:
                ans_str = "Yes"
            elif val is False:
                ans_str = "No"
            else:
                ans_str = "Unanswered"
            row.append(f'"{ans_str}"')
        row.append(str(r.get('starRating', '')))
        row.append(f'"{apprec}"')
        row.append(f'"{improv}"')
        row.append(f'"{final_m}"')
        lines.append(",".join(row))
    return "\n".join(lines)

def generate_tsv(responses):
    lines = []
    headers = ["Response ID", "Timestamp", "Student Name", "Roll Number"]
    for q in QUESTIONS:
        headers.append(f"Q{q['id']}: {q['text']}")
    headers.extend(["Q19: Rating (1-5)", "Q20: Appreciation", "Q21: Improvements", "Q22: Final Message"])
    lines.append("\t".join(headers))

    for idx, r in enumerate(responses):
        date_str = time.strftime('%Y-%m-%d %H:%M', time.localtime(r.get('timestamp', time.time()) / 1000 if r.get('timestamp', 0) > 1e11 else r.get('timestamp', time.time())))
        row = [
            f"Response #{len(responses) - idx}",
            date_str,
            str(r.get('studentName', '')),
            str(r.get('rollNumber', ''))
        ]
        answers = r.get('yesNoAnswers', {})
        for q in QUESTIONS:
            val = answers.get(str(q['id']))
            ans_str = "Yes" if val is True else ("No" if val is False else "-")
            row.append(ans_str)
        row.append(str(r.get('starRating', '-')))
        row.append(r.get('appreciation', '').replace('\n', ' ').replace('\t', ' '))
        row.append(r.get('improvements', '').replace('\n', ' ').replace('\t', ' '))
        row.append(r.get('finalMessage', '').replace('\n', ' ').replace('\t', ' '))
        lines.append("\t".join(row))
    return "\n".join(lines)

HTML_FORM_PAGE = """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
  <title>4 Years CR Leadership Feedback Form</title>
  <style>
    :root {
      --primary: #0F5132;
      --primary-light: #198754;
      --primary-container: #D1E7DD;
      --on-primary-container: #07301E;
      --gold: #F59E0B;
      --gold-dark: #D97706;
      --gold-bg: #FEF3C7;
      --yes-green: #16A34A;
      --no-rose: #E11D48;
      --bg: #F8FAF9;
      --surface: #FFFFFF;
      --text: #0F172A;
      --text-muted: #64748B;
      --border: #E2E8F0;
    }
    * { box-sizing: border-box; margin: 0; padding: 0; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif; }
    body { background-color: var(--bg); color: var(--text); padding-bottom: 40px; }
    .container { max-width: 640px; margin: 0 auto; padding: 16px; }
    
    /* Top Bar */
    .topbar { background: var(--surface); border-bottom: 1px solid var(--border); padding: 12px 16px; position: sticky; top: 0; z-index: 10; display: flex; justify-content: space-between; align-items: center; box-shadow: 0 1px 3px rgba(0,0,0,0.05); }
    .topbar-title { font-weight: 700; font-size: 16px; color: var(--primary); }
    .topbar-badge { font-size: 11px; background: var(--primary-container); color: var(--on-primary-container); padding: 4px 8px; border-radius: 12px; font-weight: 600; text-decoration: none; }
    
    /* Hero Card */
    .hero-card { background: var(--surface); border-radius: 20px; overflow: hidden; border: 1px solid var(--border); box-shadow: 0 4px 12px rgba(0,0,0,0.04); margin-bottom: 20px; }
    .hero-banner { background: linear-gradient(135deg, #07301E 0%, #0F5132 50%, #198754 100%); color: white; padding: 32px 20px 24px; position: relative; }
    .hero-stars { color: var(--gold); font-size: 20px; margin-bottom: 8px; }
    .hero-title { font-size: 22px; font-weight: 800; line-height: 1.3; }
    .hero-tenure { display: inline-block; background: var(--gold); color: #000; font-size: 11px; font-weight: 700; padding: 3px 10px; border-radius: 20px; margin-top: 10px; }
    
    .hero-content { padding: 20px; }
    .greeting-box { background: rgba(209, 231, 221, 0.4); border-left: 4px solid var(--primary); padding: 14px; border-radius: 8px; margin-bottom: 16px; font-size: 14px; line-height: 1.6; }
    .greeting-box strong { color: var(--primary); }
    
    .privacy-box { background: #F1F5F9; border-radius: 10px; padding: 12px; display: flex; align-items: center; gap: 10px; font-size: 12px; color: var(--text-muted); }
    .privacy-icon { font-size: 20px; }
    
    /* Sections */
    .section-title { font-size: 16px; font-weight: 700; color: var(--primary); margin: 24px 0 12px; display: flex; align-items: center; gap: 6px; }
    .section-sub { font-size: 12px; font-weight: 400; color: var(--text-muted); }
    
    .card { background: var(--surface); border-radius: 16px; border: 1px solid var(--border); padding: 18px; margin-bottom: 12px; box-shadow: 0 2px 4px rgba(0,0,0,0.02); }
    
    /* Inputs */
    .form-group { margin-bottom: 16px; }
    .form-group:last-child { margin-bottom: 0; }
    .label { display: block; font-weight: 600; font-size: 14px; margin-bottom: 6px; color: var(--text); }
    .label .req { color: var(--no-rose); }
    .label-hint { font-size: 11px; color: var(--text-muted); font-weight: 400; margin-bottom: 6px; }
    .input-text { width: 100%; padding: 12px 14px; border-radius: 10px; border: 1.5px solid var(--border); font-size: 15px; outline: none; transition: border-color 0.2s; background: #FFF; }
    .input-text:focus { border-color: var(--primary); }
    textarea.input-text { min-height: 80px; resize: vertical; line-height: 1.5; }
    
    /* Yes/No Question */
    .q-row { display: flex; align-items: flex-start; gap: 10px; margin-bottom: 12px; }
    .q-num { background: var(--primary-container); color: var(--on-primary-container); font-size: 12px; font-weight: 700; width: 26px; height: 26px; border-radius: 6px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
    .q-text { font-size: 14px; font-weight: 500; line-height: 1.4; flex-grow: 1; }
    
    .btn-toggle-group { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
    .toggle-btn { height: 46px; border-radius: 10px; border: 1.5px solid var(--border); background: #F8FAF9; font-size: 14px; font-weight: 600; color: var(--text); cursor: pointer; display: flex; align-items: center; justify-content: center; gap: 6px; transition: all 0.15s; }
    .toggle-btn:hover { background: #EEF2F6; }
    .toggle-btn.selected-yes { background: var(--yes-green); color: white; border-color: var(--yes-green); }
    .toggle-btn.selected-no { background: var(--no-rose); color: white; border-color: var(--no-rose); }
    
    /* Star Rating */
    .stars-wrap { display: flex; justify-content: space-around; padding: 12px 0 6px; }
    .star-btn { background: none; border: none; font-size: 34px; cursor: pointer; color: #CBD5E1; transition: transform 0.1s, color 0.15s; }
    .star-btn:hover, .star-btn:active { transform: scale(1.15); }
    .star-btn.active { color: var(--gold); }
    .rating-feedback { text-align: center; font-size: 13px; font-weight: 600; color: var(--primary); background: rgba(245, 158, 11, 0.15); padding: 8px; border-radius: 8px; margin-top: 8px; }
    
    /* Submit Bar */
    .submit-card { background: var(--surface); border-radius: 18px; border: 1px solid var(--border); padding: 20px; text-align: center; margin-top: 20px; }
    .btn-submit { width: 100%; height: 52px; background: var(--primary); color: white; border: none; border-radius: 12px; font-size: 16px; font-weight: 700; cursor: pointer; transition: background 0.2s, transform 0.1s; display: flex; align-items: center; justify-content: center; gap: 8px; }
    .btn-submit:hover { background: var(--primary-light); }
    .btn-submit:active { transform: scale(0.98); }
    .btn-submit:disabled { opacity: 0.6; cursor: not-allowed; }
    .error-alert { background: #FEE2E2; color: #991B1B; padding: 10px; border-radius: 8px; font-size: 13px; margin-bottom: 12px; display: none; text-align: left; }
    
    /* Thank You Modal */
    .modal-overlay { position: fixed; top: 0; left: 0; width: 100%; height: 100%; background: rgba(0,0,0,0.6); z-index: 100; display: none; align-items: center; justify-content: center; padding: 20px; }
    .modal-box { background: white; border-radius: 20px; max-width: 440px; width: 100%; padding: 28px 24px; text-align: center; box-shadow: 0 20px 25px -5px rgba(0,0,0,0.2); }
    .modal-icon { width: 64px; height: 64px; background: #DCFCE7; color: var(--yes-green); border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 32px; margin: 0 auto 16px; }
    .modal-title { font-size: 20px; font-weight: 800; margin-bottom: 12px; color: var(--text); }
    .modal-msg { font-size: 14px; line-height: 1.6; color: #334155; margin-bottom: 20px; }
    .btn-modal { width: 100%; padding: 14px; border-radius: 10px; font-weight: 700; font-size: 15px; border: none; cursor: pointer; background: var(--primary); color: white; }
  </style>
</head>
<body>

  <div class="topbar">
    <span class="topbar-title">CR Leadership Feedback</span>
    <a href="/admin" class="topbar-badge">📊 CR Analytics View</a>
  </div>

  <div class="container">
    <div class="hero-card">
      <div class="hero-banner">
        <div class="hero-stars">⭐⭐⭐⭐⭐</div>
        <h1 class="hero-title">4 Years CR Leadership Feedback Form</h1>
        <span class="hero-tenure">2022 – 2026 • 4 Years Tenure</span>
      </div>
      <div class="hero-content">
        <div class="greeting-box">
          <strong>Assalam-o-Alaikum Everyone!</strong><br>
          I have had the opportunity to serve as your Class Representative (CR) for the past four years. I would sincerely appreciate your honest feedback about my behavior, leadership, communication, cooperation, and overall performance.<br><br>
          Please share your genuine opinions, including my strengths and areas where I need improvement. Your feedback will help me reflect on my journey and become a better person and leader.<br><br>
          Thank you for your time and support. <strong>JazakAllah Khair!</strong>
        </div>
        <div class="privacy-box">
          <span class="privacy-icon">🔒</span>
          <div>
            <strong>Confidential Submission</strong><br>
            Only Name & Roll Number are asked for verified feedback. No email, phone, or login required.
          </div>
        </div>
      </div>
    </div>

    <form id="feedbackForm">
      <!-- Section A -->
      <div class="section-title">Section A: Student Information <span class="section-sub">• Required</span></div>
      <div class="card">
        <div class="form-group">
          <label class="label">Question 1: Student Name <span class="req">*</span></label>
          <input type="text" id="studentName" class="input-text" placeholder="Enter your full name" required>
        </div>
        <div class="form-group">
          <label class="label">Question 2: Roll Number <span class="req">*</span></label>
          <input type="text" id="rollNumber" class="input-text" placeholder="e.g. CS-2022-045" required>
        </div>
      </div>

      <!-- Section B -->
      <div class="section-title">Section B: Behavior and Personality <span class="section-sub">• Yes / No</span></div>
      <div id="sectionB"></div>

      <!-- Section C -->
      <div class="section-title">Section C: Leadership and Responsibilities <span class="section-sub">• Yes / No</span></div>
      <div id="sectionC"></div>

      <!-- Section D -->
      <div class="section-title">Section D: Overall Performance <span class="section-sub">• Yes / No</span></div>
      <div id="sectionD"></div>

      <!-- Section E -->
      <div class="section-title">Section E: Final Rating <span class="section-sub">• Required</span></div>
      <div class="card">
        <label class="label">Question 19: How would you rate my overall performance as CR over the past four years? <span class="req">*</span></label>
        <div class="label-hint">Linear scale: 1 = Poor to 5 = Excellent</div>
        <div class="stars-wrap" id="starContainer">
          <button type="button" class="star-btn" data-val="1">★</button>
          <button type="button" class="star-btn" data-val="2">★</button>
          <button type="button" class="star-btn" data-val="3">★</button>
          <button type="button" class="star-btn" data-val="4">★</button>
          <button type="button" class="star-btn" data-val="5">★</button>
        </div>
        <div class="rating-feedback" id="ratingFeedback">Tap a star to select rating (1 to 5)</div>
      </div>

      <!-- Section F -->
      <div class="section-title">Section F: Appreciation and Suggestions <span class="section-sub">• Optional</span></div>
      <div class="card">
        <div class="form-group">
          <label class="label">Question 20: What good things would you like to say about me?</label>
          <div class="label-hint">Share strengths, good memories, or support received (Optional)</div>
          <textarea id="appreciation" class="input-text" placeholder="Your comments..."></textarea>
        </div>
        <div class="form-group">
          <label class="label">Question 21: What should I improve in the future?</label>
          <div class="label-hint">Constructive advice on communication, patience, etc. (Optional)</div>
          <textarea id="improvements" class="input-text" placeholder="Your suggestions..."></textarea>
        </div>
        <div class="form-group">
          <label class="label">Question 22: Any final message or advice for me?</label>
          <div class="label-hint">Farewell wishes, prayers, or final remarks (Optional)</div>
          <textarea id="finalMessage" class="input-text" placeholder="Your message..."></textarea>
        </div>
      </div>

      <div class="submit-card">
        <div class="error-alert" id="errorAlert"></div>
        <button type="submit" class="btn-submit" id="submitBtn">
          <span>Submit Feedback</span> 🚀
        </button>
      </div>
    </form>
  </div>

  <!-- Confirmation Modal -->
  <div class="modal-overlay" id="thankYouModal">
    <div class="modal-box">
      <div class="modal-icon">✓</div>
      <h2 class="modal-title">Feedback Submitted</h2>
      <p class="modal-msg">
        Thank you for sharing your honest feedback. I truly appreciate your time, support, and suggestions. Your feedback will help me understand my strengths and improve my weaknesses. Thank you for being part of this four-year journey. JazakAllah Khair!
      </p>
      <button type="button" class="btn-modal" onclick="closeModal()">Done</button>
    </div>
  </div>

  <script>
    const QUESTIONS = """ + json.dumps(QUESTIONS) + """;
    const RATING_LABELS = { 1: "1 Star = Poor", 2: "2 Stars = Needs Improvement", 3: "3 Stars = Good", 4: "4 Stars = Very Good", 5: "5 Stars = Excellent" };
    
    const answers = {};
    let selectedRating = null;

    // Render questions into sections
    function renderQuestions() {
      QUESTIONS.forEach(q => {
        const containerId = q.section === 'B' ? 'sectionB' : (q.section === 'C' ? 'sectionC' : 'sectionD');
        const container = document.getElementById(containerId);
        
        const card = document.createElement('div');
        card.className = 'card';
        card.innerHTML = `
          <div class="q-row">
            <div class="q-num">${q.id}</div>
            <div class="q-text">${q.text}</div>
          </div>
          <div class="btn-toggle-group">
            <button type="button" class="toggle-btn" id="q_${q.id}_yes" onclick="setChoice(${q.id}, true)">
              ✓ Yes
            </button>
            <button type="button" class="toggle-btn" id="q_${q.id}_no" onclick="setChoice(${q.id}, false)">
              ✕ No
            </button>
          </div>
        `;
        container.appendChild(card);
      });
    }

    window.setChoice = function(qId, val) {
      if (answers[qId] === val) {
        delete answers[qId];
      } else {
        answers[qId] = val;
      }
      updateChoiceUI(qId);
    };

    function updateChoiceUI(qId) {
      const yesBtn = document.getElementById(`q_${qId}_yes`);
      const noBtn = document.getElementById(`q_${qId}_no`);
      yesBtn.className = 'toggle-btn' + (answers[qId] === true ? ' selected-yes' : '');
      noBtn.className = 'toggle-btn' + (answers[qId] === false ? ' selected-no' : '');
    }

    // Star rating
    const starBtns = document.querySelectorAll('.star-btn');
    starBtns.forEach(btn => {
      btn.addEventListener('click', () => {
        const val = parseInt(btn.dataset.val);
        selectedRating = val;
        updateStarsUI();
      });
    });

    function updateStarsUI() {
      starBtns.forEach(btn => {
        const val = parseInt(btn.dataset.val);
        if (selectedRating && val <= selectedRating) {
          btn.classList.add('active');
        } else {
          btn.classList.remove('active');
        }
      });
      const feedback = document.getElementById('ratingFeedback');
      if (selectedRating) {
        feedback.textContent = `⭐ ${selectedRating} / 5 • ${RATING_LABELS[selectedRating]}`;
      } else {
        feedback.textContent = "Tap a star to select rating (1 to 5)";
      }
    }

    renderQuestions();

    // Form submission
    const form = document.getElementById('feedbackForm');
    const errorAlert = document.getElementById('errorAlert');
    const submitBtn = document.getElementById('submitBtn');

    form.addEventListener('submit', async (e) => {
      e.preventDefault();
      errorAlert.style.display = 'none';

      const studentName = document.getElementById('studentName').value.trim();
      const rollNumber = document.getElementById('rollNumber').value.trim();

      if (!studentName) {
        showError("Please enter your Student Name (Question 1).");
        return;
      }
      if (!rollNumber) {
        showError("Please enter your Roll Number (Question 2).");
        return;
      }
      if (!selectedRating) {
        showError("Please select a 1 to 5 star rating (Question 19).");
        return;
      }

      submitBtn.disabled = true;
      submitBtn.innerHTML = "Submitting Feedback...";

      const payload = {
        studentName,
        rollNumber,
        yesNoAnswers: answers,
        starRating: selectedRating,
        appreciation: document.getElementById('appreciation').value.trim(),
        improvements: document.getElementById('improvements').value.trim(),
        finalMessage: document.getElementById('finalMessage').value.trim()
      };

      try {
        const res = await fetch('/api/submit', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (data.success) {
          document.getElementById('thankYouModal').style.display = 'flex';
          form.reset();
          for (let k in answers) delete answers[k];
          QUESTIONS.forEach(q => updateChoiceUI(q.id));
          selectedRating = null;
          updateStarsUI();
        } else {
          showError("Submission failed. Please try again.");
        }
      } catch (err) {
        showError("Network error. Please try again.");
      } finally {
        submitBtn.disabled = false;
        submitBtn.innerHTML = "<span>Submit Feedback</span> 🚀";
      }
    });

    function showError(msg) {
      errorAlert.textContent = msg;
      errorAlert.style.display = 'block';
      errorAlert.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }

    window.closeModal = function() {
      document.getElementById('thankYouModal').style.display = 'none';
    };
  </script>
</body>
</html>
"""

HTML_ADMIN_PAGE = """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>CR Leadership Analytics Dashboard</title>
  <style>
    :root {
      --primary: #0F5132;
      --primary-light: #198754;
      --gold: #F59E0B;
      --bg: #F8FAF9;
      --surface: #FFFFFF;
      --text: #0F172A;
      --text-muted: #64748B;
      --border: #E2E8F0;
    }
    * { box-sizing: border-box; margin: 0; padding: 0; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; }
    body { background: var(--bg); color: var(--text); padding-bottom: 40px; }
    .container { max-width: 800px; margin: 0 auto; padding: 16px; }
    .topbar { background: var(--surface); border-bottom: 1px solid var(--border); padding: 12px 16px; display: flex; justify-content: space-between; align-items: center; }
    .topbar-title { font-weight: 700; font-size: 16px; color: var(--primary); }
    .btn-link { color: var(--primary); text-decoration: none; font-weight: 600; font-size: 13px; }
    
    .kpi-row { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; margin: 16px 0; }
    .kpi-card { background: var(--surface); border: 1px solid var(--border); border-radius: 14px; padding: 16px; text-align: center; }
    .kpi-val { font-size: 24px; font-weight: 800; color: var(--primary); margin: 4px 0; }
    .kpi-lbl { font-size: 12px; color: var(--text-muted); font-weight: 600; }
    
    .actions-card { background: var(--surface); border: 1px solid var(--border); border-radius: 14px; padding: 16px; margin-bottom: 20px; display: flex; gap: 10px; flex-wrap: wrap; }
    .btn { padding: 10px 16px; border-radius: 8px; font-weight: 600; font-size: 13px; text-decoration: none; border: none; cursor: pointer; display: inline-flex; align-items: center; gap: 6px; }
    .btn-pri { background: var(--primary); color: white; }
    .btn-sec { background: #EEF2F6; color: var(--text); }
    
    .card { background: var(--surface); border: 1px solid var(--border); border-radius: 14px; padding: 16px; margin-bottom: 16px; }
    .card-title { font-size: 16px; font-weight: 700; margin-bottom: 12px; color: var(--primary); }
    
    .q-stat { border-bottom: 1px solid var(--border); padding: 10px 0; }
    .q-stat:last-child { border-bottom: none; }
    .q-header { display: flex; justify-content: space-between; font-size: 13px; font-weight: 600; margin-bottom: 6px; }
    .bar-wrap { height: 8px; background: #FFE4E6; border-radius: 4px; overflow: hidden; display: flex; }
    .bar-fill { background: #16A34A; height: 100%; transition: width 0.3s; }
    .bar-legend { display: flex; justify-content: space-between; font-size: 11px; margin-top: 4px; color: var(--text-muted); }
    
    .resp-card { border: 1px solid var(--border); border-radius: 10px; padding: 12px; margin-bottom: 10px; background: #F8FAF9; }
    .resp-head { display: flex; justify-content: space-between; font-weight: 700; font-size: 14px; margin-bottom: 6px; }
    .note-box { background: white; padding: 8px; border-radius: 6px; border: 1px solid var(--border); font-size: 13px; margin-top: 6px; }
    .note-label { font-size: 11px; font-weight: 700; color: var(--primary); }
  </style>
</head>
<body>
  <div class="topbar">
    <span class="topbar-title">CR Leadership Analytics</span>
    <a href="/" class="btn-link">← Open Feedback Form</a>
  </div>

  <div class="container">
    <div class="kpi-row">
      <div class="kpi-card">
        <div class="kpi-lbl">Total Submissions</div>
        <div class="kpi-val" id="totalCount">-</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-lbl">Average Rating</div>
        <div class="kpi-val" id="avgRating">-</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-lbl">Satisfaction</div>
        <div class="kpi-val" id="satPct">-</div>
      </div>
    </div>

    <div class="actions-card">
      <a href="/export/csv" class="btn btn-pri">📥 Download CSV for Excel/Sheets</a>
      <button onclick="copyGoogleSheetsTsv()" class="btn btn-sec">📋 Copy for Google Sheets (Paste in cell A1)</button>
      <a href="/download-apk" class="btn btn-sec">📱 Download Android APK</a>
    </div>

    <div class="card">
      <div class="card-title">Question Breakdown (Yes vs No)</div>
      <div id="questionsContainer"></div>
    </div>

    <div class="card">
      <div class="card-title">Student Submissions</div>
      <div id="responsesContainer"></div>
    </div>
  </div>

  <script>
    async function loadData() {
      const res = await fetch('/api/responses');
      const list = await res.json();
      
      document.getElementById('totalCount').textContent = list.length;
      
      const ratings = list.map(r => r.starRating).filter(Boolean);
      const avg = ratings.length ? (ratings.reduce((a,b)=>a+b, 0) / ratings.length).toFixed(1) : '-';
      document.getElementById('avgRating').textContent = avg !== '-' ? `⭐ ${avg}` : '-';

      const q15Answered = list.filter(r => r.yesNoAnswers && r.yesNoAnswers['15'] !== undefined);
      const q15Yes = q15Answered.filter(r => r.yesNoAnswers['15'] === true).length;
      const sat = q15Answered.length ? Math.round((q15Yes / q15Answered.length) * 100) : '-';
      document.getElementById('satPct').textContent = sat !== '-' ? `${sat}%` : '-';

      renderQuestions(list);
      renderSubmissions(list);
    }

    const QUESTIONS = """ + json.dumps(QUESTIONS) + """;

    function renderQuestions(list) {
      const c = document.getElementById('questionsContainer');
      c.innerHTML = '';
      QUESTIONS.forEach(q => {
        const answered = list.filter(r => r.yesNoAnswers && r.yesNoAnswers[q.id.toString()] !== undefined);
        const yes = answered.filter(r => r.yesNoAnswers[q.id.toString()] === true).length;
        const no = answered.length - yes;
        const pct = answered.length ? Math.round((yes / answered.length) * 100) : 0;

        const d = document.createElement('div');
        d.className = 'q-stat';
        d.innerHTML = `
          <div class="q-header">
            <span><b>Q${q.id}:</b> ${q.text}</span>
            <span>${pct}% Yes</span>
          </div>
          <div class="bar-wrap">
            <div class="bar-fill" style="width: ${pct}%"></div>
          </div>
          <div class="bar-legend">
            <span>Yes: ${yes}</span>
            <span>No: ${no}</span>
          </div>
        `;
        c.appendChild(d);
      });
    }

    function renderSubmissions(list) {
      const c = document.getElementById('responsesContainer');
      c.innerHTML = '';
      if (!list.length) {
        c.innerHTML = '<p style="color:#64748B; font-size:13px;">No submissions yet.</p>';
        return;
      }
      list.forEach((r, idx) => {
        const dateStr = new Date(r.timestamp > 1e11 ? r.timestamp : r.timestamp * 1000).toLocaleString();
        const card = document.createElement('div');
        card.className = 'resp-card';
        card.innerHTML = `
          <div class="resp-head">
            <span>${r.studentName || 'Student'} <span style="color:#0F5132; font-weight:600;">(${r.rollNumber || 'N/A'})</span></span>
            <span style="font-size:12px; color:#64748B;">⭐ ${r.starRating || '-'}/5</span>
          </div>
          <div style="font-size:11px; color:#64748B; margin-bottom:6px;">${dateStr}</div>
          ${r.appreciation ? `<div class="note-box"><div class="note-label">Q20 • Appreciation:</div>${r.appreciation}</div>` : ''}
          ${r.improvements ? `<div class="note-box"><div class="note-label">Q21 • Future Improvements:</div>${r.improvements}</div>` : ''}
          ${r.finalMessage ? `<div class="note-box"><div class="note-label">Q22 • Final Message:</div>${r.finalMessage}</div>` : ''}
        `;
        c.appendChild(card);
      });
    }

    async function copyGoogleSheetsTsv() {
      const res = await fetch('/export/tsv');
      const text = await res.text();
      await navigator.clipboard.writeText(text);
      alert("Table data copied! Open Google Sheets and press Ctrl+V (or Paste) into cell A1.");
    }

    loadData();
  </script>
</body>
</html>
"""

class FeedbackHandler(BaseHTTPRequestHandler):
    def do_HEAD(self):
        self.do_GET()

    def do_GET(self):
        url = urllib.parse.urlparse(self.path)
        path = url.path

        if path in ["/", "/index.html"]:
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.end_headers()
            self.wfile.write(HTML_FORM_PAGE.encode("utf-8"))

        elif path in ["/admin", "/analytics"]:
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.end_headers()
            self.wfile.write(HTML_ADMIN_PAGE.encode("utf-8"))

        elif path == "/api/responses":
            responses = load_responses()
            self.send_response(200)
            self.send_header("Content-Type", "application/json; charset=utf-8")
            self.end_headers()
            self.wfile.write(json.dumps(responses).encode("utf-8"))

        elif path == "/export/csv":
            responses = load_responses()
            csv_content = generate_csv(responses)
            self.send_response(200)
            self.send_header("Content-Type", "text/csv; charset=utf-8")
            self.send_header("Content-Disposition", f"attachment; filename=\"CR_Feedback_Responses_{int(time.time())}.csv\"")
            self.end_headers()
            self.wfile.write(csv_content.encode("utf-8"))

        elif path == "/export/tsv":
            responses = load_responses()
            tsv_content = generate_tsv(responses)
            self.send_response(200)
            self.send_header("Content-Type", "text/tab-separated-values; charset=utf-8")
            self.end_headers()
            self.wfile.write(tsv_content.encode("utf-8"))

        elif path == "/download-apk":
            if os.path.exists(APK_FILE):
                self.send_response(200)
                self.send_header("Content-Type", "application/vnd.android.package-archive")
                self.send_header("Content-Disposition", "attachment; filename=\"CR_Leadership_Feedback.apk\"")
                with open(APK_FILE, "rb") as f:
                    content = f.read()
                self.send_header("Content-Length", str(len(content)))
                self.end_headers()
                self.wfile.write(content)
            else:
                self.send_response(404)
                self.end_headers()
                self.wfile.write(b"APK not found")
        else:
            self.send_response(404)
            self.end_headers()
            self.wfile.write(b"Not Found")

    def do_POST(self):
        if self.path == "/api/submit":
            content_length = int(self.headers.get("Content-Length", 0))
            body = self.rfile.read(content_length)
            try:
                data = json.loads(body.decode("utf-8"))
                responses = load_responses()
                new_entry = {
                    "id": f"resp-{int(time.time() * 1000)}",
                    "timestamp": int(time.time() * 1000),
                    "studentName": data.get("studentName", "Anonymous"),
                    "rollNumber": data.get("rollNumber", "N/A"),
                    "yesNoAnswers": data.get("yesNoAnswers", {}),
                    "starRating": data.get("starRating"),
                    "appreciation": data.get("appreciation", ""),
                    "improvements": data.get("improvements", ""),
                    "finalMessage": data.get("finalMessage", "")
                }
                responses.insert(0, new_entry)
                save_responses(responses)

                self.send_response(200)
                self.send_header("Content-Type", "application/json; charset=utf-8")
                self.end_headers()
                self.wfile.write(json.dumps({"success": True, "id": new_entry["id"]}).encode("utf-8"))
            except Exception as e:
                self.send_response(400)
                self.send_header("Content-Type", "application/json; charset=utf-8")
                self.end_headers()
                self.wfile.write(json.dumps({"success": False, "error": str(e)}).encode("utf-8"))
        else:
            self.send_response(404)
            self.end_headers()

def run(port=3000):
    server_address = ("0.0.0.0", port)
    HTTPServer.allow_reuse_address = True
    httpd = HTTPServer(server_address, FeedbackHandler)
    print(f"CR Feedback Web Server listening on port {port}...")
    httpd.serve_forever()

if __name__ == "__main__":
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 3000
    run(port)
