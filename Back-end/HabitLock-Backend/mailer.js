let nodemailer = null;
try {
    nodemailer = require("nodemailer");
} catch (_) {
    nodemailer = null;
}

async function sendPasswordResetEmail(toEmail, fullName, otpCode) {
    const gmailUser = (process.env.GMAIL_USER || "").trim();
    const gmailPass = (process.env.GMAIL_APP_PASSWORD || "").trim();

    const isPlaceholder =
        !gmailUser ||
        !gmailPass ||
        gmailUser === "your_email@gmail.com" ||
        gmailPass === "your_16_char_gmail_app_password";

    if (!nodemailer || isPlaceholder) {
        console.warn("[Mailer] Gmail SMTP not configured or nodemailer missing. OTP for", toEmail, "is:", otpCode);
        return {
            sent: false,
            mode: "dev_fallback",
            message: "SMTP chưa được cấu hình trên server — dùng mã OTP thử nghiệm."
        };
    }

    const transporter = nodemailer.createTransport({
        service: "gmail",
        auth: {
            user: gmailUser,
            pass: gmailPass
        }
    });

    const htmlBody = `
        <div style="font-family: Arial, sans-serif; max-width: 520px; margin: 0 auto; padding: 24px; border-radius: 16px; border: 1px solid #E5E7EB; background: #FFFFFF;">
            <div style="display:flex; align-items:center; gap:10px; margin-bottom: 16px;">
                <span style="display:inline-block; width:36px; height:36px; line-height:36px; text-align:center; border-radius:10px; background:#0D9488; color:#FFFFFF; font-weight:bold;">HL</span>
                <span style="font-size: 20px; font-weight: bold; color: #111827;">HabitLock</span>
            </div>
            <h2 style="color: #111827; margin-top: 0;">Khôi phục mật khẩu tài khoản</h2>
            <p style="color: #4B5563; line-height: 1.6;">Xin chào <strong>${fullName || "bạn"}</strong>,</p>
            <p style="color: #4B5563; line-height: 1.6;">Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản HabitLock của bạn. Vui lòng nhập mã OTP gồm 6 chữ số dưới đây vào ứng dụng:</p>
            <div style="margin: 24px 0; text-align: center;">
                <span style="display: inline-block; padding: 14px 28px; font-size: 32px; font-weight: bold; letter-spacing: 8px; color: #0D9488; background: #F0FDFA; border: 2px dashed #0D9488; border-radius: 12px;">
                    ${otpCode}
                </span>
            </div>
            <p style="color: #6B7280; font-size: 13px;">Mã có hiệu lực trong <strong>15 phút</strong>. Nếu bạn không yêu cầu đặt lại mật khẩu, vui lòng bỏ qua email này.</p>
            <hr style="border: none; border-top: 1px solid #E5E7EB; margin: 20px 0;"/>
            <p style="color: #9CA3AF; font-size: 12px;">HabitLock — Xây dựng kỷ luật và thói quen bền vững mỗi ngày.</p>
        </div>
    `;

    await transporter.sendMail({
        from: `"HabitLock App" <${gmailUser}>`,
        to: toEmail,
        subject: `[HabitLock] Mã OTP đặt lại mật khẩu: ${otpCode}`,
        text: `Xin chào ${fullName || "bạn"}, mã OTP đặt lại mật khẩu HabitLock của bạn là: ${otpCode} (hiệu lực 15 phút).`,
        html: htmlBody
    });

    return {
        sent: true,
        mode: "gmail_smtp",
        message: "Mã OTP đã được gửi về Gmail của bạn."
    };
}

module.exports = { sendPasswordResetEmail };
