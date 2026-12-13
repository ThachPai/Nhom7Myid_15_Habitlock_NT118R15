const BLUEPRINTS = [
    {
        id: "bp_exercise",
        title: "Xây dựng thói quen tập thể dục",
        subtitle: "Từ 5 phút khởi động đến lịch tập bền vững",
        icon: "🏃",
        color: "#EF4444",
        habitType: "health",
        groupName: "Sức khỏe",
        defaultHabitName: "Tập thể dục mỗi ngày",
        unit: "phút",
        initialTarget: 5,
        finalTarget: 45,
        proofType: "photo",
        stages: [
            { stage: 1, title: "Giai đoạn 1 – Làm quen", duration: "Tuần 1", targetValue: 5, description: "Tập 5 phút mỗi ngày, tập trung vào việc bắt đầu và tạo phản xạ." },
            { stage: 2, title: "Giai đoạn 2 – Hình thành", duration: "Tuần 2", targetValue: 15, description: "Tăng lên 10–15 phút mỗi ngày với các bài giãn cơ hoặc cardio nhẹ." },
            { stage: 3, title: "Giai đoạn 3 – Ổn định", duration: "Tuần 3–4", targetValue: 30, description: "Duy trì lịch tập cố định 30 phút và lựa chọn bài tập yêu thích." },
            { stage: 4, title: "Giai đoạn 4 – Phát triển", duration: "Sau 30 ngày", targetValue: 45, description: "Tự thiết lập mục tiêu dài hạn phù hợp với thể lực của bạn." }
        ]
    },
    {
        id: "bp_reading",
        title: "Xây dựng thói quen đọc sách",
        subtitle: "Mở rộng kiến thức không áp lực mỗi ngày",
        icon: "📚",
        color: "#2563EB",
        habitType: "good",
        groupName: "Học tập",
        defaultHabitName: "Đọc sách mỗi ngày",
        unit: "trang",
        initialTarget: 5,
        finalTarget: 25,
        proofType: "photo",
        stages: [
            { stage: 1, title: "Giai đoạn 1 – Làm quen", duration: "Tuần 1", targetValue: 5, description: "Đọc 5 trang mỗi ngày trước khi đi ngủ để tránh cảm giác ngại." },
            { stage: 2, title: "Giai đoạn 2 – Hình thành", duration: "Tuần 2", targetValue: 10, description: "Tăng lên 10 trang mỗi ngày và ghi chú 1 ý hay nhất." },
            { stage: 3, title: "Giai đoạn 3 – Ổn định", duration: "Tuần 3–4", targetValue: 20, description: "Duy trì đều đặn 20 trang mỗi ngày vào khung giờ cố định." },
            { stage: 4, title: "Giai đoạn 4 – Phát triển", duration: "Sau 30 ngày", targetValue: 25, description: "Đọc 25+ trang mỗi ngày và tổng hợp lại kiến thức mỗi tuần." }
        ]
    },
    {
        id: "bp_language",
        title: "Lộ trình học ngoại ngữ",
        subtitle: "Tích lũy từ vựng và nghe nói đều đặn",
        icon: "🌍",
        color: "#8B5CF6",
        habitType: "good",
        groupName: "Học tập",
        defaultHabitName: "Học tiếng Anh",
        unit: "phút",
        initialTarget: 10,
        finalTarget: 45,
        proofType: "none",
        stages: [
            { stage: 1, title: "Giai đoạn 1 – Làm quen", duration: "Tuần 1", targetValue: 10, description: "Học 10 phút mỗi ngày (5 từ vựng + nghe 1 đoạn ngắn)." },
            { stage: 2, title: "Giai đoạn 2 – Hình thành", duration: "Tuần 2", targetValue: 20, description: "Tăng lên 20 phút: luyện nghe kết hợp lặp lại phát âm." },
            { stage: 3, title: "Giai đoạn 3 – Ổn định", duration: "Tuần 3–4", targetValue: 30, description: "30 phút mỗi ngày: đọc tin tức ngắn hoặc viết nhật ký bằng ngoại ngữ." },
            { stage: 4, title: "Giai đoạn 4 – Phát triển", duration: "Sau 30 ngày", targetValue: 45, description: "Luyện giao tiếp và đặt mục tiêu chứng chỉ dài hạn." }
        ]
    },
    {
        id: "bp_sleep",
        title: "Lộ trình ngủ sớm đúng giờ",
        subtitle: "Ngắt điện thoại và phục hồi năng lượng sâu",
        icon: "🌙",
        color: "#0D9488",
        habitType: "health",
        groupName: "Sức khỏe",
        defaultHabitName: "Ngủ sớm trước 23:00",
        unit: "lần",
        initialTarget: 1,
        finalTarget: 1,
        proofType: "qr",
        stages: [
            { stage: 1, title: "Giai đoạn 1 – Làm quen", duration: "Tuần 1", targetValue: 1, description: "Đặt báo thức nhắc tắt màn hình trước giờ ngủ 15 phút." },
            { stage: 2, title: "Giai đoạn 2 – Hình thành", duration: "Tuần 2", targetValue: 1, description: "Bật chặn app mạng xã hội sau 22:30 và quét QR đầu giường." },
            { stage: 3, title: "Giai đoạn 3 – Ổn định", duration: "Tuần 3–4", targetValue: 1, description: "Duy trì giờ đi ngủ cố định cả cuối tuần, không chênh quá 30 phút." },
            { stage: 4, title: "Giai đoạn 4 – Phát triển", duration: "Sau 30 ngày", targetValue: 1, description: "Kết hợp thói quen dậy sớm 6:00 AM để tối ưu nhịp sinh học." }
        ]
    },
    {
        id: "bp_coding",
        title: "Lộ trình học lập trình mỗi ngày",
        subtitle: "Code đều đặn để nâng trình thực chiến",
        icon: "💻",
        color: "#F97316",
        habitType: "good",
        groupName: "Sự nghiệp",
        defaultHabitName: "Luyện tập lập trình",
        unit: "phút",
        initialTarget: 15,
        finalTarget: 60,
        proofType: "photo",
        stages: [
            { stage: 1, title: "Giai đoạn 1 – Làm quen", duration: "Tuần 1", targetValue: 15, description: "Giải 1 bài tập nhỏ hoặc viết 15 phút code mỗi ngày." },
            { stage: 2, title: "Giai đoạn 2 – Hình thành", duration: "Tuần 2", targetValue: 30, description: "Code 30 phút mỗi ngày và commit tiến độ lên GitHub." },
            { stage: 3, title: "Giai đoạn 3 – Ổn định", duration: "Tuần 3–4", targetValue: 45, description: "Xây dựng mini-project thực tế 45 phút mỗi ngày." },
            { stage: 4, title: "Giai đoạn 4 – Phát triển", duration: "Sau 30 ngày", targetValue: 60, description: "Duy trì 60 phút deep-work kết hợp đọc tài liệu chuyên sâu." }
        ]
    }
];

module.exports = { BLUEPRINTS };
