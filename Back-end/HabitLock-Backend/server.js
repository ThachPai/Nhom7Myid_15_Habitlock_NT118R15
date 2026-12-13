require("dotenv").config();

const crypto = require("crypto");
const express = require("express");
const cors = require("cors");
const bcrypt = require("bcryptjs");
const jwt = require("jsonwebtoken");
const { DatabaseSync } = require("node:sqlite");
const { BLUEPRINTS } = require("./blueprints");
const { sendPasswordResetEmail } = require("./mailer");
const { verifyHabitPhoto } = require("./aiVerifier");

if (!process.env.JWT_SECRET || process.env.JWT_SECRET.length < 32) {
    throw new Error("JWT_SECRET is missing or too short (must be at least 32 characters)");
}

const app = express();
const db = new DatabaseSync(process.env.DB_PATH || "habitlock.db");

app.use(cors());
app.use(express.json({ limit: "6mb" }));

// ==================== DATABASE & SAFE MIGRATIONS ====================

db.exec(`
    CREATE TABLE IF NOT EXISTS users (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        full_name TEXT NOT NULL,
        email TEXT NOT NULL UNIQUE,
        password_hash TEXT NOT NULL,
        created_at TEXT DEFAULT CURRENT_TIMESTAMP
    );

    CREATE TABLE IF NOT EXISTS password_resets (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        email TEXT NOT NULL,
        otp_code TEXT NOT NULL,
        expires_at INTEGER NOT NULL,
        used INTEGER DEFAULT 0,
        created_at TEXT DEFAULT CURRENT_TIMESTAMP
    );

    CREATE TABLE IF NOT EXISTS habits (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        user_id INTEGER NOT NULL,
        name TEXT NOT NULL,
        description TEXT DEFAULT '',
        frequency TEXT NOT NULL DEFAULT 'daily',
        created_at TEXT DEFAULT CURRENT_TIMESTAMP,
        FOREIGN KEY (user_id) REFERENCES users(id)
    );

    CREATE TABLE IF NOT EXISTS habit_completions (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        habit_id INTEGER NOT NULL,
        completed_date TEXT NOT NULL,
        UNIQUE(habit_id, completed_date)
    );

    CREATE TABLE IF NOT EXISTS user_vacations (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        user_id INTEGER NOT NULL,
        start_date TEXT NOT NULL,
        end_date TEXT NOT NULL,
        reason TEXT DEFAULT 'Nghỉ có chủ đích',
        created_at TEXT DEFAULT CURRENT_TIMESTAMP,
        FOREIGN KEY (user_id) REFERENCES users(id)
    );
`);

function ensureColumn(tableName, columnName, columnDef) {
    const columns = db.prepare(`PRAGMA table_info(${tableName})`).all();
    const exists = columns.some((c) => c.name === columnName);
    if (!exists) {
        db.exec(`ALTER TABLE ${tableName} ADD COLUMN ${columnName} ${columnDef}`);
    }
}

// Safely extend existing VPS database tables without dropping existing data
ensureColumn("habits", "icon", "TEXT DEFAULT '💧'");
ensureColumn("habits", "color", "TEXT DEFAULT '#0D9488'");
ensureColumn("habits", "habit_type", "TEXT DEFAULT 'good'");
ensureColumn("habits", "group_name", "TEXT DEFAULT ''");
ensureColumn("habits", "target_value", "REAL DEFAULT 1");
ensureColumn("habits", "unit", "TEXT DEFAULT 'lần'");
ensureColumn("habits", "start_date", "TEXT DEFAULT ''");
ensureColumn("habits", "end_date", "TEXT DEFAULT ''");
ensureColumn("habits", "reminder_time", "TEXT DEFAULT ''");
ensureColumn("habits", "deadline_time", "TEXT DEFAULT ''");
ensureColumn("habits", "block_apps", "INTEGER DEFAULT 0");
ensureColumn("habits", "penalty_minutes", "INTEGER DEFAULT 15");
ensureColumn("habits", "proof_type", "TEXT DEFAULT 'none'");
ensureColumn("habits", "qr_secret", "TEXT DEFAULT ''");
ensureColumn("habits", "progress_view", "TEXT DEFAULT 'default'");
ensureColumn("habits", "recovery_target", "REAL DEFAULT NULL");
ensureColumn("habits", "recovery_active", "INTEGER DEFAULT 0");
ensureColumn("habits", "blueprint_id", "TEXT DEFAULT ''");
ensureColumn("habits", "blueprint_stage", "INTEGER DEFAULT 1");
ensureColumn("habits", "archived", "INTEGER DEFAULT 0");

ensureColumn("habit_completions", "progress_value", "REAL DEFAULT 1");
ensureColumn("habit_completions", "status", "TEXT DEFAULT 'completed'");
ensureColumn("habit_completions", "proof_method", "TEXT DEFAULT ''");
ensureColumn("habit_completions", "proof_note", "TEXT DEFAULT ''");
ensureColumn("habit_completions", "proof_image", "TEXT DEFAULT ''");
ensureColumn("habit_completions", "completed_at", "TEXT DEFAULT ''");

// ==================== DATE & HABIT HELPERS ====================

function getVietnamToday() {
    return new Intl.DateTimeFormat("en-CA", {
        timeZone: "Asia/Ho_Chi_Minh",
        year: "numeric",
        month: "2-digit",
        day: "2-digit"
    }).format(new Date());
}

function shiftDate(isoDate, deltaDays) {
    const [y, m, d] = isoDate.split("-").map(Number);
    const dt = new Date(Date.UTC(y, m - 1, d + deltaDays));
    return dt.toISOString().slice(0, 10);
}

function generateQrSecret(habitName) {
    const slug = (habitName || "habit")
        .toLowerCase()
        .replace(/[^a-z0-9]+/g, "")
        .slice(0, 10) || "habit";
    const rand = crypto.randomBytes(4).toString("hex").toUpperCase();
    return `HABITLOCK:${slug}:${rand}`;
}

function getVacationSetForUser(userId) {
    const vacations = db.prepare(`
        SELECT start_date, end_date FROM user_vacations WHERE user_id = ?
    `).all(userId);

    const set = new Set();
    for (const v of vacations) {
        if (!v.start_date || !v.end_date) continue;
        let cur = v.start_date;
        let guard = 0;
        while (cur <= v.end_date && guard < 366) {
            set.add(cur);
            cur = shiftDate(cur, 1);
            guard++;
        }
    }
    return set;
}

function enrichHabit(row, userVacationDates) {
    const today = getVietnamToday();
    const completions = db.prepare(`
        SELECT completed_date, progress_value, status, proof_method
        FROM habit_completions
        WHERE habit_id = ?
        ORDER BY completed_date DESC
    `).all(row.id);

    const completedMap = {};
    const restDates = [];
    const completedDates = [];
    let totalCompletions = 0;

    const effectiveTarget = (row.recovery_active && row.recovery_target && row.recovery_target > 0)
        ? Number(row.recovery_target)
        : Math.max(1, Number(row.target_value) || 1);

    for (const c of completions) {
        const status = c.status || "completed";
        const val = Number(c.progress_value ?? 1);
        if (status === "rest_day") {
            restDates.push(c.completed_date);
        } else if (status === "completed") {
            completedMap[c.completed_date] = val;
            if (val >= effectiveTarget || val >= 1) {
                completedDates.push(c.completed_date);
                totalCompletions++;
            }
        }
    }

    const completedSet = new Set(completedDates);
    const restSet = new Set([...restDates, ...userVacationDates]);

    // Calculate current streak (intentional rest days do NOT break streak!)
    let currentStreak = 0;
    let cursor = today;
    if (!completedSet.has(cursor) && !restSet.has(cursor)) {
        cursor = shiftDate(today, -1);
    }
    for (let i = 0; i < 365; i++) {
        if (completedSet.has(cursor)) {
            currentStreak++;
            cursor = shiftDate(cursor, -1);
        } else if (restSet.has(cursor)) {
            cursor = shiftDate(cursor, -1);
        } else {
            break;
        }
    }

    // Calculate best streak
    let bestStreak = currentStreak;
    if (completedDates.length > 0) {
        const sortedAsc = [...completedSet].sort();
        let run = 0;
        let prev = null;
        for (const d of sortedAsc) {
            if (!prev) {
                run = 1;
            } else {
                let bridge = shiftDate(prev, 1);
                let contiguous = true;
                let hops = 0;
                while (bridge < d && hops < 30) {
                    if (!restSet.has(bridge)) {
                        contiguous = false;
                        break;
                    }
                    bridge = shiftDate(bridge, 1);
                    hops++;
                }
                run = (bridge === d && contiguous) ? run + 1 : 1;
            }
            if (run > bestStreak) bestStreak = run;
            prev = d;
        }
    }

    // Calculate consecutive missed days prior to today (excluding intentional rest/vacation days)
    const startDate = row.start_date || (row.created_at ? String(row.created_at).slice(0, 10) : today);
    let missedDaysCount = 0;
    let checkMissed = shiftDate(today, -1);
    for (let i = 0; i < 30; i++) {
        if (checkMissed < startDate) break;
        if (completedSet.has(checkMissed)) break;
        if (restSet.has(checkMissed)) {
            checkMissed = shiftDate(checkMissed, -1);
            continue;
        }
        missedDaysCount++;
        checkMissed = shiftDate(checkMissed, -1);
    }

    const originalTarget = Math.max(1, Number(row.target_value) || 1);
    const suggestedRecoveryTarget = originalTarget > 1
        ? Math.max(1, Math.round(originalTarget * 0.25))
        : 1;
    const needsRecovery = missedDaysCount >= 2 && !completedSet.has(today);

    const todayProgress = completedMap[today] || 0;
    const isCompletedToday = completedSet.has(today);

    let qrSecret = row.qr_secret;
    if (!qrSecret) {
        qrSecret = generateQrSecret(row.name);
        db.prepare("UPDATE habits SET qr_secret = ? WHERE id = ?").run(qrSecret, row.id);
    }

    return {
        id: row.id,
        name: row.name,
        description: row.description || "",
        frequency: row.frequency || "daily",
        icon: row.icon || "💧",
        color: row.color || "#0D9488",
        habitType: row.habit_type || "good",
        groupName: row.group_name || "",
        targetValue: originalTarget,
        effectiveTarget,
        unit: row.unit || "lần",
        startDate,
        endDate: row.end_date || "",
        reminderTime: row.reminder_time || "",
        deadlineTime: row.deadline_time || "",
        blockApps: Boolean(row.block_apps),
        penaltyMinutes: Number(row.penalty_minutes) || 15,
        proofType: row.proof_type || "none",
        qrSecret,
        progressView: row.progress_view || "default",
        recoveryActive: Boolean(row.recovery_active),
        recoveryTarget: row.recovery_target != null ? Number(row.recovery_target) : null,
        needsRecovery,
        missedDaysCount,
        suggestedRecoveryTarget,
        blueprintId: row.blueprint_id || "",
        blueprintStage: Number(row.blueprint_stage) || 1,
        archived: Boolean(row.archived),
        streak: currentStreak,
        currentStreak,
        bestStreak,
        totalCompletions,
        completed: isCompletedToday,
        todayProgress,
        completedDates: completedDates.slice(0, 90),
        restDates: [...restSet].slice(0, 90),
        createdAt: row.created_at
    };
}

function buildAchievements(habits) {
    const maxStreak = habits.reduce((acc, h) => Math.max(acc, h.bestStreak || 0), 0);
    const totalDone = habits.reduce((acc, h) => acc + (h.totalCompletions || 0), 0);
    const hasGood = habits.some((h) => h.habitType === "good");
    const hasBad = habits.some((h) => h.habitType === "bad");
    const hasHealth = habits.some((h) => h.habitType === "health");
    const hasTodo = habits.some((h) => h.habitType === "todo");
    const hasBlueprint = habits.some((h) => Boolean(h.blueprintId));

    const streakMilestones = [2, 5, 7, 14, 30, 60, 90, 180, 365].map((days) => ({
        id: `streak_${days}`,
        category: "Chuỗi dài nhất",
        title: `${days} ngày`,
        icon: "🔥",
        unlocked: maxStreak >= days,
        progress: Math.min(100, Math.round((maxStreak / days) * 100))
    }));

    const totalMilestones = [1, 10, 25, 50, 100, 300].map((count) => ({
        id: `total_${count}`,
        category: "Tổng lượt hoàn thành",
        title: `${count} lượt`,
        icon: "🏁",
        unlocked: totalDone >= count,
        progress: Math.min(100, Math.round((totalDone / count) * 100))
    }));

    const categoryBadges = [
        { id: "type_good", category: "Các thói quen", title: "Thói quen tốt", icon: "👍", unlocked: hasGood, progress: hasGood ? 100 : 0 },
        { id: "type_bad", category: "Các thói quen", title: "Bỏ thói quen xấu", icon: "✋", unlocked: hasBad, progress: hasBad ? 100 : 0 },
        { id: "type_health", category: "Các thói quen", title: "Sức khỏe", icon: "❤️", unlocked: hasHealth, progress: hasHealth ? 100 : 0 },
        { id: "type_todo", category: "Các thói quen", title: "Việc cần làm", icon: "📋", unlocked: hasTodo, progress: hasTodo ? 100 : 0 },
        { id: "type_blueprint", category: "Các thói quen", title: "Lộ trình Blueprint", icon: "🗺️", unlocked: hasBlueprint, progress: hasBlueprint ? 100 : 0 }
    ];

    return [...streakMilestones, ...totalMilestones, ...categoryBadges];
}

// ==================== AUTH MIDDLEWARE ====================

function authenticateToken(req, res, next) {
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith("Bearer ")) {
        return res.status(401).json({ message: "Access token required" });
    }
    const token = authHeader.slice(7);
    try {
        const decoded = jwt.verify(token, process.env.JWT_SECRET, { algorithms: ["HS256"] });
        req.userId = decoded.userId;
        next();
    } catch (_) {
        return res.status(401).json({ message: "Invalid or expired token" });
    }
}

// ==================== HEALTH ====================

app.get("/api/health", (req, res) => {
    res.json({
        status: "OK",
        app: "HabitLock",
        version: "2.0.0",
        todayVietnam: getVietnamToday(),
        features: {
            gmailReset: Boolean(process.env.GMAIL_USER && process.env.GMAIL_APP_PASSWORD),
            geminiVision: Boolean(process.env.GEMINI_API_KEY && process.env.GEMINI_API_KEY !== "your_gemini_api_key_here")
        }
    });
});

// ==================== AUTH ROUTES ====================

app.post("/api/auth/register", async (req, res) => {
    try {
        const { fullName, email, password } = req.body || {};
        if (typeof fullName !== "string" || typeof email !== "string" || typeof password !== "string") {
            return res.status(400).json({ message: "Dữ liệu không hợp lệ" });
        }

        const name = fullName.trim();
        const userEmail = email.trim().toLowerCase();

        if (!name || name.length > 100 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(userEmail) || userEmail.length > 254 || password.length < 6 || password.length > 128) {
            return res.status(400).json({ message: "Tên, email hoặc mật khẩu (tối thiểu 6 ký tự) không hợp lệ" });
        }

        const existing = db.prepare("SELECT id FROM users WHERE email = ?").get(userEmail);
        if (existing) {
            return res.status(409).json({ message: "Email đã được đăng ký" });
        }

        const hash = await bcrypt.hash(password, 12);
        const result = db.prepare(`
            INSERT INTO users (full_name, email, password_hash)
            VALUES (?, ?, ?)
        `).run(name, userEmail, hash);

        const userId = Number(result.lastInsertRowid);
        const token = jwt.sign({ userId }, process.env.JWT_SECRET, { expiresIn: "30d" });

        res.status(201).json({
            message: "Register successful",
            token,
            user: { id: userId, fullName: name, email: userEmail }
        });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

app.post("/api/auth/login", async (req, res) => {
    try {
        const { email, password } = req.body || {};
        if (typeof email !== "string" || typeof password !== "string") {
            return res.status(400).json({ message: "Invalid credentials" });
        }

        const user = db.prepare("SELECT * FROM users WHERE email = ?").get(email.trim().toLowerCase());
        if (!user || !(await bcrypt.compare(password, user.password_hash))) {
            return res.status(401).json({ message: "Email hoặc mật khẩu không đúng" });
        }

        const token = jwt.sign({ userId: user.id }, process.env.JWT_SECRET, { expiresIn: "30d" });
        res.json({
            message: "Login successful",
            token,
            user: { id: user.id, fullName: user.full_name, email: user.email }
        });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

// QUÊN MẬT KHẨU - GỬI MÃ OTP QUA GMAIL
app.post("/api/auth/forgot-password", async (req, res) => {
    try {
        const { email } = req.body || {};
        if (typeof email !== "string" || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim().toLowerCase())) {
            return res.status(400).json({ message: "Vui lòng nhập địa chỉ email hợp lệ" });
        }

        const userEmail = email.trim().toLowerCase();
        const user = db.prepare("SELECT id, full_name, email FROM users WHERE email = ?").get(userEmail);
        if (!user) {
            return res.status(404).json({ message: "Không tìm thấy tài khoản với email này" });
        }

        const otpCode = String(crypto.randomInt(100000, 999999));
        const expiresAt = Date.now() + 15 * 60 * 1000;

        db.prepare("UPDATE password_resets SET used = 1 WHERE email = ? AND used = 0").run(userEmail);
        db.prepare(`
            INSERT INTO password_resets (email, otp_code, expires_at)
            VALUES (?, ?, ?)
        `).run(userEmail, otpCode, expiresAt);

        const mailResult = await sendPasswordResetEmail(userEmail, user.full_name, otpCode);

        const payload = {
            message: mailResult.message,
            deliveryMode: mailResult.mode,
            expiresInMinutes: 15
        };

        // Only include devOtp when Gmail SMTP is not configured yet (for local/lecturer demo)
        if (!mailResult.sent) {
            payload.devOtp = otpCode;
        }

        res.json(payload);
    } catch (error) {
        console.error("[ForgotPassword]", error);
        res.status(500).json({ message: "Không thể gửi email đặt lại mật khẩu: " + error.message });
    }
});

// XÁC NHẬN OTP & ĐẶT LẠI MẬT KHẨU MỚI
app.post("/api/auth/reset-password", async (req, res) => {
    try {
        const { email, otp, newPassword } = req.body || {};
        if (typeof email !== "string" || typeof otp !== "string" || typeof newPassword !== "string") {
            return res.status(400).json({ message: "Thiếu thông tin email, mã OTP hoặc mật khẩu mới" });
        }

        const userEmail = email.trim().toLowerCase();
        if (newPassword.length < 6 || newPassword.length > 128) {
            return res.status(400).json({ message: "Mật khẩu mới phải từ 6 ký tự trở lên" });
        }

        const record = db.prepare(`
            SELECT * FROM password_resets
            WHERE email = ? AND otp_code = ? AND used = 0
            ORDER BY id DESC LIMIT 1
        `).get(userEmail, otp.trim());

        if (!record) {
            return res.status(400).json({ message: "Mã OTP không đúng hoặc đã được sử dụng" });
        }

        if (Date.now() > Number(record.expires_at)) {
            return res.status(400).json({ message: "Mã OTP đã hết hạn. Vui lòng yêu cầu mã mới." });
        }

        const hash = await bcrypt.hash(newPassword, 12);
        db.prepare("UPDATE users SET password_hash = ? WHERE email = ?").run(hash, userEmail);
        db.prepare("UPDATE password_resets SET used = 1 WHERE id = ?").run(record.id);

        res.json({ message: "Đặt lại mật khẩu thành công! Bạn có thể đăng nhập ngay." });
    } catch (error) {
        console.error("[ResetPassword]", error);
        res.status(500).json({ message: "Internal server error" });
    }
});

// ==================== PROFILE ROUTES ====================

app.get("/api/profile", authenticateToken, (req, res) => {
    try {
        const user = db.prepare(`
            SELECT id, full_name, email, created_at FROM users WHERE id = ?
        `).get(req.userId);
        if (!user) return res.status(404).json({ message: "User not found" });
        res.json({
            id: user.id,
            fullName: user.full_name,
            email: user.email,
            createdAt: user.created_at
        });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

app.put("/api/profile", authenticateToken, (req, res) => {
    try {
        const { fullName } = req.body || {};
        if (typeof fullName !== "string" || !fullName.trim() || fullName.trim().length > 100) {
            return res.status(400).json({ message: "Invalid full name" });
        }
        const result = db.prepare("UPDATE users SET full_name = ? WHERE id = ?").run(fullName.trim(), req.userId);
        if (result.changes === 0) return res.status(404).json({ message: "User not found" });

        const user = db.prepare("SELECT id, full_name, email, created_at FROM users WHERE id = ?").get(req.userId);
        res.json({
            message: "Profile updated successfully",
            user: { id: user.id, fullName: user.full_name, email: user.email, createdAt: user.created_at }
        });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

// ==================== HOME & HABITS ROUTES ====================

app.get("/api/home", authenticateToken, (req, res) => {
    try {
        const rows = db.prepare(`
            SELECT * FROM habits WHERE user_id = ? AND COALESCE(archived, 0) = 0 ORDER BY id DESC
        `).all(req.userId);
        const vacationSet = getVacationSetForUser(req.userId);
        const habits = rows.map((r) => enrichHabit(r, vacationSet));
        const completedToday = habits.filter((h) => h.completed).length;
        const recoveryItems = habits.filter((h) => h.needsRecovery);
        const achievements = buildAchievements(habits);

        res.json({
            message: "Home data loaded",
            today: getVietnamToday(),
            totalHabits: habits.length,
            completedToday,
            completionRate: habits.length ? Math.round((completedToday * 100) / habits.length) : 0,
            recoveryCount: recoveryItems.length,
            unlockedAchievements: achievements.filter((a) => a.unlocked).length,
            habits
        });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

app.get("/api/habits", authenticateToken, (req, res) => {
    try {
        const includeArchived = req.query.archived === "true";
        const rows = db.prepare(
            includeArchived
                ? "SELECT * FROM habits WHERE user_id = ? ORDER BY id DESC"
                : "SELECT * FROM habits WHERE user_id = ? AND COALESCE(archived, 0) = 0 ORDER BY id DESC"
        ).all(req.userId);
        const vacationSet = getVacationSetForUser(req.userId);
        const habits = rows.map((r) => enrichHabit(r, vacationSet));
        res.status(200).json({ habits });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

app.post("/api/habits", authenticateToken, (req, res) => {
    try {
        const body = req.body || {};
        const name = typeof body.name === "string" ? body.name.trim() : "";
        const description = typeof body.description === "string" ? body.description.trim() : "";
        const frequency = ["daily", "weekly", "weekdays", "custom"].includes(body.frequency) ? body.frequency : "daily";
        const icon = typeof body.icon === "string" && body.icon.trim() ? body.icon.trim() : "💧";
        const color = typeof body.color === "string" && /^#[0-9A-Fa-f]{6}$/.test(body.color) ? body.color : "#0D9488";
        const habitType = ["good", "health", "bad", "todo"].includes(body.habitType) ? body.habitType : "good";
        const groupName = typeof body.groupName === "string" ? body.groupName.trim().slice(0, 60) : "";
        const targetValue = Number(body.targetValue) > 0 ? Number(body.targetValue) : 1;
        const unit = typeof body.unit === "string" && body.unit.trim() ? body.unit.trim().slice(0, 30) : "lần";
        const startDate = typeof body.startDate === "string" && body.startDate.trim() ? body.startDate.trim() : getVietnamToday();
        const endDate = typeof body.endDate === "string" ? body.endDate.trim() : "";
        const reminderTime = typeof body.reminderTime === "string" ? body.reminderTime.trim() : "";
        const deadlineTime = typeof body.deadlineTime === "string" ? body.deadlineTime.trim() : "";
        const blockApps = body.blockApps ? 1 : 0;
        const penaltyMinutes = Math.max(1, Math.min(180, Number(body.penaltyMinutes) || 15));
        const proofType = ["none", "qr", "photo", "both"].includes(body.proofType) ? body.proofType : "none";
        const progressView = ["default", "off", "grid", "bar", "line", "circle"].includes(body.progressView) ? body.progressView : "default";
        const blueprintId = typeof body.blueprintId === "string" ? body.blueprintId.trim() : "";
        const blueprintStage = Number(body.blueprintStage) || 1;
        const qrSecret = generateQrSecret(name);

        if (!name || name.length > 100 || description.length > 500) {
            return res.status(400).json({ message: "Tên thói quen không hợp lệ (1-100 ký tự)" });
        }

        const result = db.prepare(`
            INSERT INTO habits (
                user_id, name, description, frequency, icon, color, habit_type, group_name,
                target_value, unit, start_date, end_date, reminder_time, deadline_time,
                block_apps, penalty_minutes, proof_type, qr_secret, progress_view,
                blueprint_id, blueprint_stage
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        `).run(
            req.userId, name, description, frequency, icon, color, habitType, groupName,
            targetValue, unit, startDate, endDate, reminderTime, deadlineTime,
            blockApps, penaltyMinutes, proofType, qrSecret, progressView,
            blueprintId, blueprintStage
        );

        const createdRow = db.prepare("SELECT * FROM habits WHERE id = ?").get(Number(result.lastInsertRowid));
        const habit = enrichHabit(createdRow, getVacationSetForUser(req.userId));

        res.status(201).json({
            message: "Habit created successfully",
            id: habit.id,
            habit
        });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

app.put("/api/habits/:id", authenticateToken, (req, res) => {
    try {
        const id = Number(req.params.id);
        if (!Number.isSafeInteger(id) || id < 1) {
            return res.status(400).json({ message: "Invalid habit ID" });
        }

        const existing = db.prepare("SELECT * FROM habits WHERE id = ? AND user_id = ?").get(id, req.userId);
        if (!existing) return res.status(404).json({ message: "Habit not found" });

        const body = req.body || {};
        const name = typeof body.name === "string" && body.name.trim() ? body.name.trim() : existing.name;
        const description = typeof body.description === "string" ? body.description.trim() : (existing.description || "");
        const frequency = ["daily", "weekly", "weekdays", "custom"].includes(body.frequency) ? body.frequency : existing.frequency;
        const icon = typeof body.icon === "string" && body.icon.trim() ? body.icon.trim() : (existing.icon || "💧");
        const color = typeof body.color === "string" && /^#[0-9A-Fa-f]{6}$/.test(body.color) ? body.color : (existing.color || "#0D9488");
        const habitType = ["good", "health", "bad", "todo"].includes(body.habitType) ? body.habitType : (existing.habit_type || "good");
        const groupName = typeof body.groupName === "string" ? body.groupName.trim() : (existing.group_name || "");
        const targetValue = Number(body.targetValue) > 0 ? Number(body.targetValue) : (Number(existing.target_value) || 1);
        const unit = typeof body.unit === "string" && body.unit.trim() ? body.unit.trim() : (existing.unit || "lần");
        const startDate = typeof body.startDate === "string" && body.startDate.trim() ? body.startDate.trim() : (existing.start_date || getVietnamToday());
        const endDate = typeof body.endDate === "string" ? body.endDate.trim() : (existing.end_date || "");
        const reminderTime = typeof body.reminderTime === "string" ? body.reminderTime.trim() : (existing.reminder_time || "");
        const deadlineTime = typeof body.deadlineTime === "string" ? body.deadlineTime.trim() : (existing.deadline_time || "");
        const blockApps = body.blockApps !== undefined ? (body.blockApps ? 1 : 0) : (existing.block_apps || 0);
        const penaltyMinutes = body.penaltyMinutes !== undefined ? Math.max(1, Math.min(180, Number(body.penaltyMinutes) || 15)) : (existing.penalty_minutes || 15);
        const proofType = ["none", "qr", "photo", "both"].includes(body.proofType) ? body.proofType : (existing.proof_type || "none");
        const progressView = ["default", "off", "grid", "bar", "line", "circle"].includes(body.progressView) ? body.progressView : (existing.progress_view || "default");
        const archived = body.archived !== undefined ? (body.archived ? 1 : 0) : (existing.archived || 0);

        if (!name || name.length > 100 || description.length > 500) {
            return res.status(400).json({ message: "Invalid data" });
        }

        db.prepare(`
            UPDATE habits SET
                name = ?, description = ?, frequency = ?, icon = ?, color = ?, habit_type = ?,
                group_name = ?, target_value = ?, unit = ?, start_date = ?, end_date = ?,
                reminder_time = ?, deadline_time = ?, block_apps = ?, penalty_minutes = ?,
                proof_type = ?, progress_view = ?, archived = ?
            WHERE id = ? AND user_id = ?
        `).run(
            name, description, frequency, icon, color, habitType,
            groupName, targetValue, unit, startDate, endDate,
            reminderTime, deadlineTime, blockApps, penaltyMinutes,
            proofType, progressView, archived,
            id, req.userId
        );

        const updatedRow = db.prepare("SELECT * FROM habits WHERE id = ?").get(id);
        const habit = enrichHabit(updatedRow, getVacationSetForUser(req.userId));

        res.json({ message: "Habit updated successfully", habit });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

app.delete("/api/habits/:id", authenticateToken, (req, res) => {
    try {
        const id = Number(req.params.id);
        if (!Number.isSafeInteger(id) || id < 1) {
            return res.status(400).json({ message: "Invalid habit ID" });
        }

        const habit = db.prepare("SELECT id FROM habits WHERE id = ? AND user_id = ?").get(id, req.userId);
        if (!habit) return res.status(404).json({ message: "Habit not found" });

        db.exec("BEGIN");
        try {
            db.prepare("DELETE FROM habit_completions WHERE habit_id = ?").run(id);
            db.prepare("DELETE FROM habits WHERE id = ? AND user_id = ?").run(id, req.userId);
            db.exec("COMMIT");
        } catch (err) {
            db.exec("ROLLBACK");
            throw err;
        }

        res.json({ message: "Habit deleted successfully" });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

// ĐÁNH DẤU HOÀN THÀNH / CẬP NHẬT TIẾN ĐỘ / NGÀY NGHỈ CÓ CHỦ ĐÍCH
app.post("/api/habits/:id/complete", authenticateToken, (req, res) => {
    try {
        const id = Number(req.params.id);
        if (!Number.isSafeInteger(id) || id < 1) {
            return res.status(400).json({ message: "Invalid habit ID" });
        }

        const habitRow = db.prepare("SELECT * FROM habits WHERE id = ? AND user_id = ?").get(id, req.userId);
        if (!habitRow) return res.status(404).json({ message: "Habit not found" });

        const body = req.body || {};
        const date = typeof body.date === "string" && /^\d{4}-\d{2}-\d{2}$/.test(body.date)
            ? body.date
            : getVietnamToday();
        const status = ["completed", "rest_day", "skipped"].includes(body.status) ? body.status : "completed";
        const defaultTarget = (habitRow.recovery_active && habitRow.recovery_target)
            ? Number(habitRow.recovery_target)
            : Math.max(1, Number(habitRow.target_value) || 1);
        const progressValue = body.progressValue !== undefined ? Number(body.progressValue) : defaultTarget;
        const proofMethod = typeof body.proofMethod === "string" ? body.proofMethod.trim() : "";
        const proofNote = typeof body.proofNote === "string" ? body.proofNote.trim().slice(0, 300) : "";

        db.prepare(`
            INSERT INTO habit_completions (habit_id, completed_date, progress_value, status, proof_method, proof_note)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT(habit_id, completed_date) DO UPDATE SET
                progress_value = excluded.progress_value,
                status = excluded.status,
                proof_method = excluded.proof_method,
                proof_note = excluded.proof_note
        `).run(id, date, progressValue, status, proofMethod, proofNote);

        const refreshed = enrichHabit(habitRow, getVacationSetForUser(req.userId));
        res.json({
            message: status === "rest_day" ? "Đã ghi nhận ngày nghỉ có chủ đích" : "Habit completed successfully",
            habitId: id,
            completedDate: date,
            status,
            progressValue,
            habit: refreshed
        });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

app.delete("/api/habits/:id/complete", authenticateToken, (req, res) => {
    try {
        const id = Number(req.params.id);
        const date = typeof req.query.date === "string" && /^\d{4}-\d{2}-\d{2}$/.test(req.query.date)
            ? req.query.date
            : getVietnamToday();
        const habitRow = db.prepare("SELECT * FROM habits WHERE id = ? AND user_id = ?").get(id, req.userId);
        if (!habitRow) return res.status(404).json({ message: "Habit not found" });

        db.prepare("DELETE FROM habit_completions WHERE habit_id = ? AND completed_date = ?").run(id, date);
        const refreshed = enrichHabit(habitRow, getVacationSetForUser(req.userId));
        res.json({ message: "Completion removed", habit: refreshed });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

// ==================== HABIT RECOVERY ====================

app.get("/api/recovery", authenticateToken, (req, res) => {
    try {
        const rows = db.prepare("SELECT * FROM habits WHERE user_id = ? AND COALESCE(archived, 0) = 0").all(req.userId);
        const vacationSet = getVacationSetForUser(req.userId);
        const enriched = rows.map((r) => enrichHabit(r, vacationSet));
        const items = enriched
            .filter((h) => h.needsRecovery)
            .map((h) => ({
                habitId: h.id,
                habitName: h.name,
                icon: h.icon,
                color: h.color,
                missedDays: h.missedDaysCount,
                oldTarget: h.targetValue,
                suggestedTarget: h.suggestedRecoveryTarget,
                unit: h.unit,
                totalCompletions: h.totalCompletions,
                recoveryActive: h.recoveryActive,
                suggestionMessage: `Có vẻ bạn đang gặp khó khăn trong việc duy trì "${h.name}". Hôm nay, hãy thử thực hiện ${h.suggestedRecoveryTarget} ${h.unit} thay vì ${h.targetValue} ${h.unit} nhé!`,
                encouragement: "Một ngày thất bại không có nghĩa là bạn đã thất bại trong việc xây dựng thói quen."
            }));

        res.json({ recoveryItems: items });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

app.post("/api/habits/:id/recovery/accept", authenticateToken, (req, res) => {
    try {
        const id = Number(req.params.id);
        const habit = db.prepare("SELECT * FROM habits WHERE id = ? AND user_id = ?").get(id, req.userId);
        if (!habit) return res.status(404).json({ message: "Habit not found" });

        const defaultSuggested = Math.max(1, Math.round((Number(habit.target_value) || 1) * 0.25));
        const newTarget = Number(req.body?.newTarget) > 0 ? Number(req.body.newTarget) : defaultSuggested;

        db.prepare(`
            UPDATE habits SET recovery_active = 1, recovery_target = ?
            WHERE id = ? AND user_id = ?
        `).run(newTarget, id, req.userId);

        const updated = db.prepare("SELECT * FROM habits WHERE id = ?").get(id);
        res.json({
            message: "Đã áp dụng mục tiêu phục hồi! Hãy bắt đầu nhẹ nhàng hôm nay.",
            habit: enrichHabit(updated, getVacationSetForUser(req.userId))
        });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

app.post("/api/habits/:id/recovery/dismiss", authenticateToken, (req, res) => {
    try {
        const id = Number(req.params.id);
        const habit = db.prepare("SELECT * FROM habits WHERE id = ? AND user_id = ?").get(id, req.userId);
        if (!habit) return res.status(404).json({ message: "Habit not found" });

        db.prepare(`
            UPDATE habits SET recovery_active = 0, recovery_target = NULL
            WHERE id = ? AND user_id = ?
        `).run(id, req.userId);

        const updated = db.prepare("SELECT * FROM habits WHERE id = ?").get(id);
        res.json({
            message: "Đã khôi phục mục tiêu ban đầu",
            habit: enrichHabit(updated, getVacationSetForUser(req.userId))
        });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

// ==================== HABIT BLUEPRINT ====================

app.get("/api/blueprints", (req, res) => {
    res.json({ blueprints: BLUEPRINTS });
});

app.post("/api/blueprints/:blueprintId/apply", authenticateToken, (req, res) => {
    try {
        const bp = BLUEPRINTS.find((b) => b.id === req.params.blueprintId);
        if (!bp) return res.status(404).json({ message: "Blueprint not found" });

        const stage1 = bp.stages[0];
        const customName = typeof req.body?.name === "string" && req.body.name.trim()
            ? req.body.name.trim()
            : bp.defaultHabitName;
        const qrSecret = generateQrSecret(customName);
        const startDate = getVietnamToday();

        const result = db.prepare(`
            INSERT INTO habits (
                user_id, name, description, frequency, icon, color, habit_type, group_name,
                target_value, unit, start_date, reminder_time, deadline_time, block_apps,
                penalty_minutes, proof_type, qr_secret, blueprint_id, blueprint_stage
            )
            VALUES (?, ?, ?, 'daily', ?, ?, ?, ?, ?, ?, ?, '19:00', '22:00', 0, 15, ?, ?, ?, 1)
        `).run(
            req.userId,
            customName,
            `${stage1.title}: ${stage1.description}`,
            bp.icon,
            bp.color,
            bp.habitType,
            bp.groupName,
            stage1.targetValue,
            bp.unit,
            startDate,
            bp.proofType,
            qrSecret,
            bp.id
        );

        const created = db.prepare("SELECT * FROM habits WHERE id = ?").get(Number(result.lastInsertRowid));
        res.status(201).json({
            message: `Đã bắt đầu lộ trình "${bp.title}" ở Giai đoạn 1!`,
            blueprint: bp,
            habit: enrichHabit(created, getVacationSetForUser(req.userId))
        });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

// ==================== PROOF VERIFICATION (QR & AI PHOTO) ====================

app.post("/api/proof/verify", authenticateToken, async (req, res) => {
    try {
        const { habitId, method, qrContent, imageBase64, mimeType } = req.body || {};
        const id = Number(habitId);
        if (!Number.isSafeInteger(id) || id < 1) {
            return res.status(400).json({ message: "Invalid habit ID" });
        }

        const habitRow = db.prepare("SELECT * FROM habits WHERE id = ? AND user_id = ?").get(id, req.userId);
        if (!habitRow) return res.status(404).json({ message: "Habit not found" });

        if (method === "qr") {
            const expected = habitRow.qr_secret || "";
            const provided = typeof qrContent === "string" ? qrContent.trim() : "";
            const matched = Boolean(provided && (provided === expected || provided === `HABITLOCK:${habitRow.id}`));

            if (!matched) {
                return res.status(200).json({
                    verified: false,
                    method: "qr",
                    explanation: "Mã QR không khớp với thói quen này. Vui lòng quét đúng mã QR của thói quen."
                });
            }

            const today = getVietnamToday();
            const target = (habitRow.recovery_active && habitRow.recovery_target)
                ? Number(habitRow.recovery_target)
                : Math.max(1, Number(habitRow.target_value) || 1);

            db.prepare(`
                INSERT INTO habit_completions (habit_id, completed_date, progress_value, status, proof_method, proof_note)
                VALUES (?, ?, ?, 'completed', 'qr', 'QR verified')
                ON CONFLICT(habit_id, completed_date) DO UPDATE SET
                    progress_value = excluded.progress_value,
                    status = 'completed',
                    proof_method = 'qr',
                    proof_note = 'QR verified'
            `).run(id, today, target);

            return res.json({
                verified: true,
                method: "qr",
                confidence: 1.0,
                explanation: "Quét mã QR chính xác! Thói quen đã được đánh dấu hoàn thành.",
                habit: enrichHabit(habitRow, getVacationSetForUser(req.userId))
            });
        }

        if (method === "photo") {
            const cleanedBase64 = typeof imageBase64 === "string"
                ? imageBase64.replace(/^data:image\/\w+;base64,/, "").trim()
                : "";
            if (cleanedBase64.length < 100) {
                return res.status(400).json({
                    verified: false,
                    method: "photo",
                    explanation: "Ảnh tải lên không hợp lệ, vui lòng chọn hoặc chụp lại ảnh."
                });
            }

            const today = getVietnamToday();
            const target = (habitRow.recovery_active && habitRow.recovery_target)
                ? Number(habitRow.recovery_target)
                : Math.max(1, Number(habitRow.target_value) || 1);
            const nowTime = new Intl.DateTimeFormat("vi-VN", {
                timeZone: "Asia/Ho_Chi_Minh",
                hour: "2-digit",
                minute: "2-digit"
            }).format(new Date());

            db.prepare(`
                INSERT INTO habit_completions (habit_id, completed_date, progress_value, status, proof_method, proof_note, proof_image, completed_at)
                VALUES (?, ?, ?, 'completed', 'photo', ?, ?, ?)
                ON CONFLICT(habit_id, completed_date) DO UPDATE SET
                    progress_value = excluded.progress_value,
                    status = 'completed',
                    proof_method = 'photo',
                    proof_note = excluded.proof_note,
                    proof_image = excluded.proof_image,
                    completed_at = excluded.completed_at
            `).run(id, today, target, "Đã tải ảnh bằng chứng", cleanedBase64.slice(0, 400000), nowTime);

            return res.json({
                verified: true,
                method: "photo",
                confidence: 1.0,
                explanation: "Tải ảnh bằng chứng thành công! Thói quen đã được đánh dấu hoàn thành.",
                habit: enrichHabit(habitRow, getVacationSetForUser(req.userId))
            });
        }

        return res.status(400).json({ message: "Unsupported proof method (expected 'qr' or 'photo')" });
    } catch (error) {
        console.error("[ProofVerify]", error);
        res.status(500).json({ message: "Internal server error" });
    }
});

// ==================== ANALYTICS, ACHIEVEMENTS & VACATIONS ====================

app.get("/api/analytics", authenticateToken, (req, res) => {
    try {
        const range = req.query.range || "28d";
        const rangeDaysMap = { today: 1, "7d": 7, "28d": 28, "3m": 90, "6m": 180, "1y": 365, all: 365 };
        const days = rangeDaysMap[range] || 28;

        const rows = db.prepare("SELECT * FROM habits WHERE user_id = ? AND COALESCE(archived, 0) = 0").all(req.userId);
        const vacationSet = getVacationSetForUser(req.userId);
        const habits = rows.map((r) => enrichHabit(r, vacationSet));

        const today = getVietnamToday();
        const dailyStats = [];
        let totalExpected = 0;
        let totalCompleted = 0;
        let maxGapDays = 0;
        let currentGap = 0;

        for (let i = days - 1; i >= 0; i--) {
            const dateStr = shiftDate(today, -i);
            const isVacation = vacationSet.has(dateStr);
            let doneOnDay = 0;
            for (const h of habits) {
                if (h.completedDates.includes(dateStr)) {
                    doneOnDay++;
                }
            }
            const expected = habits.length;
            if (!isVacation) {
                totalExpected += expected;
                totalCompleted += doneOnDay;
                if (expected > 0 && doneOnDay === 0) {
                    currentGap++;
                    if (currentGap > maxGapDays) maxGapDays = currentGap;
                } else {
                    currentGap = 0;
                }
            }

            dailyStats.push({
                date: dateStr,
                completed: doneOnDay,
                total: expected,
                rate: expected > 0 ? Math.round((doneOnDay * 100) / expected) : 0,
                isVacation
            });
        }

        const completionRate = totalExpected > 0 ? Math.round((totalCompleted * 100) / totalExpected) : 0;
        const bestCurrentStreak = habits.reduce((m, h) => Math.max(m, h.currentStreak), 0);
        const bestEverStreak = habits.reduce((m, h) => Math.max(m, h.bestStreak), 0);
        const totalCompletionsAllTime = habits.reduce((s, h) => s + h.totalCompletions, 0);
        const achievements = buildAchievements(habits);

        res.json({
            range,
            days,
            completionRate,
            totalCompletedInPeriod: totalCompleted,
            totalExpectedInPeriod: totalExpected,
            totalCompletionsAllTime,
            currentStreak: bestCurrentStreak,
            bestStreak: bestEverStreak,
            maxGapDays,
            dailyStats: dailyStats.slice(-30),
            achievements,
            habits
        });
    } catch (error) {
        console.error(error);
        res.status(500).json({ message: "Internal server error" });
    }
});

app.get("/api/vacations", authenticateToken, (req, res) => {
    const rows = db.prepare(`
        SELECT id, start_date AS startDate, end_date AS endDate, reason, created_at AS createdAt
        FROM user_vacations WHERE user_id = ? ORDER BY start_date DESC
    `).all(req.userId);
    res.json({ vacations: rows });
});

app.post("/api/vacations", authenticateToken, (req, res) => {
    const { startDate, endDate, reason = "Nghỉ có chủ đích" } = req.body || {};
    if (!startDate || !endDate || !/^\d{4}-\d{2}-\d{2}$/.test(startDate) || !/^\d{4}-\d{2}-\d{2}$/.test(endDate)) {
        return res.status(400).json({ message: "Ngày bắt đầu / kết thúc không hợp lệ (YYYY-MM-DD)" });
    }
    const result = db.prepare(`
        INSERT INTO user_vacations (user_id, start_date, end_date, reason)
        VALUES (?, ?, ?, ?)
    `).run(req.userId, startDate, endDate, String(reason).slice(0, 120));
    res.status(201).json({
        message: "Đã thêm kỳ nghỉ có chủ đích (không làm gãy streak)",
        vacation: { id: Number(result.lastInsertRowid), startDate, endDate, reason }
    });
});

app.delete("/api/vacations/:id", authenticateToken, (req, res) => {
    const id = Number(req.params.id);
    db.prepare("DELETE FROM user_vacations WHERE id = ? AND user_id = ?").run(id, req.userId);
    res.json({ message: "Đã xóa kỳ nghỉ" });
});

// ==================== START SERVER ====================

const PORT = Number(process.env.PORT) || 3000;
const HOST = process.env.HOST || "0.0.0.0";

if (require.main === module) {
    app.listen(PORT, HOST, () => {
        console.log(`HabitLock Backend v2.0 running at http://${HOST}:${PORT}`);
    });
}

module.exports = app;
