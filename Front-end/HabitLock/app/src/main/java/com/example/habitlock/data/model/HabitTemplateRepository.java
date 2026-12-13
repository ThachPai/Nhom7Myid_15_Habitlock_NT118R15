package com.example.habitlock.data.model;

import java.util.ArrayList;
import java.util.List;

public class HabitTemplateRepository {

    public static List<HabitTemplate> getAllTemplates() {
        List<HabitTemplate> list = new ArrayList<>();

        // Tốt (Good) - giống Grit trang 6
        list.add(new HabitTemplate("Dọn giường", "Gấp chăn gối gọn gàng ngay sau khi thức dậy", "🛏️", "#0D9488", "good", "Phổ biến nhất", 1, "lần", "photo"));
        list.add(new HabitTemplate("Uống nước", "Bổ sung đủ nước lọc mỗi ngày", "💧", "#2563EB", "good", "Phổ biến nhất", 8, "ly", "photo"));
        list.add(new HabitTemplate("Tắm nước lạnh", "Tăng sự tỉnh táo và sức bền tinh thần", "❄️", "#06B6D4", "good", "Phổ biến nhất", 1, "lần", "none"));
        list.add(new HabitTemplate("Uống vitamin", "Uống bổ sung vitamin đúng giờ", "💊", "#10B981", "good", "Phổ biến nhất", 1, "lần", "photo"));
        list.add(new HabitTemplate("Thức dậy đúng giờ", "Dậy sớm và quét mã QR ở phòng tắm", "⏰", "#F59E0B", "good", "Phổ biến nhất", 1, "lần", "qr"));
        list.add(new HabitTemplate("Ăn uống lành mạnh", "Tăng rau xanh, hạn chế đồ chiên rán", "🥗", "#16A34A", "good", "Phổ biến nhất", 3, "bữa", "photo"));
        list.add(new HabitTemplate("Đánh răng", "Đánh răng đủ 2 lần sáng và tối", "🪥", "#3B82F6", "good", "Phổ biến nhất", 2, "lần", "qr"));
        list.add(new HabitTemplate("Đọc sách", "Đọc sách giấy hoặc ebook mỗi ngày", "📖", "#7C3AED", "good", "Phổ biến nhất", 20, "trang", "photo"));
        list.add(new HabitTemplate("Thiền định", "Hít thở sâu và thư giãn tâm trí", "🧘", "#8B5CF6", "good", "Phổ biến nhất", 10, "phút", "none"));
        list.add(new HabitTemplate("Học ngoại ngữ", "Ôn từ vựng và luyện nghe mỗi ngày", "🌍", "#2563EB", "good", "Học tập", 20, "phút", "none"));

        // Sức khỏe (Health) - giống Grit trang 6
        list.add(new HabitTemplate("Số bước chân", "Đi bộ đủ mục tiêu bước mỗi ngày", "👟", "#10B981", "health", "Hoạt động", 8000, "bước", "none"));
        list.add(new HabitTemplate("Chạy bộ", "Chạy bộ ngoài trời hoặc trên máy", "🏃", "#EF4444", "health", "Hoạt động", 30, "phút", "photo"));
        list.add(new HabitTemplate("Đạp xe", "Đạp xe rèn luyện tim mạch", "🚴", "#0D9488", "health", "Hoạt động", 30, "phút", "photo"));
        list.add(new HabitTemplate("Bơi lội", "Tập bơi nâng cao thể lực toàn thân", "🏊", "#0284C7", "health", "Hoạt động", 30, "phút", "none"));
        list.add(new HabitTemplate("Yoga & Giãn cơ", "Giãn cơ giúp giảm đau vai gáy", "🧘‍♀️", "#8B5CF6", "health", "Hoạt động", 15, "phút", "photo"));
        list.add(new HabitTemplate("Tập gym", "Tập luyện sức mạnh theo giáo án", "🏋️", "#EA580C", "health", "Hoạt động", 45, "phút", "photo"));
        list.add(new HabitTemplate("Ngủ đủ 8 tiếng", "Đi ngủ đúng giờ trước 23:00", "🌙", "#4F46E5", "health", "Nghỉ ngơi", 8, "giờ", "qr"));

        // Xấu (Bad habits to quit) - giống Grit trang 6
        list.add(new HabitTemplate("Đừng ăn vặt khuya", "Không ăn đồ ngọt / snack sau 21:00", "🍔", "#EF4444", "bad", "Cơ thể", 1, "ngày", "none"));
        list.add(new HabitTemplate("Đừng cắn móng tay", "Giữ tay sạch và tránh cắn móng khi căng thẳng", "✋", "#DC2626", "bad", "Cơ thể", 1, "ngày", "none"));
        list.add(new HabitTemplate("Ngồi ít hơn", "Đứng dậy vận động sau mỗi 45 phút ngồi làm việc", "🪑", "#F97316", "bad", "Cơ thể", 1, "ngày", "none"));
        list.add(new HabitTemplate("Đừng lướt mạng xã hội quá nhiều", "Hạn chế TikTok/Facebook để giữ tập trung", "📵", "#E11D48", "bad", "Sức khỏe tinh thần", 1, "ngày", "none"));
        list.add(new HabitTemplate("Đừng thức khuya", "Ngừng dùng điện thoại trước khi đi ngủ", "🦉", "#B91C1C", "bad", "Sức khỏe tinh thần", 1, "ngày", "qr"));
        list.add(new HabitTemplate("Đừng than phiền", "Giữ thái độ tích cực trong suốt cả ngày", "😶", "#DC2626", "bad", "Sức khỏe tinh thần", 1, "ngày", "none"));

        // Việc cần làm (To-do) - giống Grit trang 7
        list.add(new HabitTemplate("Lên kế hoạch ngày mới", "Viết 3 mục tiêu quan trọng nhất trong ngày", "📝", "#2563EB", "todo", "Phổ biến nhất", 1, "lần", "photo"));
        list.add(new HabitTemplate("Lập ngân sách & ghi chi tiêu", "Ghi chép lại toàn bộ chi tiêu trong ngày", "💰", "#16A34A", "todo", "Phổ biến nhất", 1, "lần", "none"));
        list.add(new HabitTemplate("Ôn bài & làm bài tập", "Hoàn thành bài tập trên lớp đúng hạn", "🎓", "#7C3AED", "todo", "Phổ biến nhất", 60, "phút", "photo"));
        list.add(new HabitTemplate("Dọn dẹp bàn làm việc", "Sắp xếp bàn học gọn gàng cuối ngày", "🧹", "#0D9488", "todo", "Phổ biến nhất", 1, "lần", "photo"));
        list.add(new HabitTemplate("Kiểm tra email & lịch họp", "Phản hồi email quan trọng đúng giờ", "📧", "#0284C7", "todo", "Phổ biến nhất", 1, "lần", "none"));

        return list;
    }

    public static List<BlueprintResponse.HabitBlueprint> getOfflineBlueprints() {
        List<BlueprintResponse.HabitBlueprint> list = new ArrayList<>();

        list.add(makeBp("bp_exercise", "Xây dựng thói quen tập thể dục", "Từ 5 phút khởi động đến lịch tập bền vững",
                "🏃", "#EF4444", "health", "Sức khỏe", "Tập thể dục mỗi ngày", "phút", 5, 45, "photo",
                new String[][]{
                        {"1", "Giai đoạn 1 – Làm quen", "Tuần 1", "5", "Tập 5 phút mỗi ngày, tập trung vào việc bắt đầu."},
                        {"2", "Giai đoạn 2 – Hình thành", "Tuần 2", "15", "Tăng lên 10–15 phút mỗi ngày với các bài cơ bản."},
                        {"3", "Giai đoạn 3 – Ổn định", "Tuần 3–4", "30", "Duy trì lịch tập 30 phút và lựa chọn bài tập yêu thích."},
                        {"4", "Giai đoạn 4 – Phát triển", "Sau 30 ngày", "45", "Tự thiết lập mục tiêu dài hạn phù hợp với khả năng."}
                }));

        list.add(makeBp("bp_reading", "Xây dựng thói quen đọc sách", "Mở rộng kiến thức không áp lực mỗi ngày",
                "📚", "#2563EB", "good", "Học tập", "Đọc sách mỗi ngày", "trang", 5, 25, "photo",
                new String[][]{
                        {"1", "Giai đoạn 1 – Làm quen", "Tuần 1", "5", "Đọc 5 trang mỗi ngày trước khi ngủ để không bị ngại."},
                        {"2", "Giai đoạn 2 – Hình thành", "Tuần 2", "10", "Tăng lên 10 trang mỗi ngày và ghi chú 1 ý tâm đắc."},
                        {"3", "Giai đoạn 3 – Ổn định", "Tuần 3–4", "20", "Duy trì đều đặn 20 trang mỗi ngày đúng khung giờ."},
                        {"4", "Giai đoạn 4 – Phát triển", "Sau 30 ngày", "25", "Đọc 25+ trang mỗi ngày và tổng hợp lại mỗi tuần."}
                }));

        list.add(makeBp("bp_language", "Lộ trình học ngoại ngữ", "Tích lũy từ vựng và nghe nói đều đặn",
                "🌍", "#7C3AED", "good", "Học tập", "Học ngoại ngữ", "phút", 10, 45, "none",
                new String[][]{
                        {"1", "Giai đoạn 1 – Làm quen", "Tuần 1", "10", "Học 10 phút mỗi ngày (5 từ mới + nghe 1 đoạn ngắn)."},
                        {"2", "Giai đoạn 2 – Hình thành", "Tuần 2", "20", "Tăng lên 20 phút kết hợp luyện phát âm."},
                        {"3", "Giai đoạn 3 – Ổn định", "Tuần 3–4", "30", "30 phút đọc tin tức ngắn hoặc viết nhật ký ngoại ngữ."},
                        {"4", "Giai đoạn 4 – Phát triển", "Sau 30 ngày", "45", "Luyện giao tiếp và đặt mục tiêu chứng chỉ dài hạn."}
                }));

        list.add(makeBp("bp_sleep", "Lộ trình ngủ sớm đúng giờ", "Ngắt điện thoại và phục hồi năng lượng sâu",
                "🌙", "#0D9488", "health", "Sức khỏe", "Ngủ sớm trước 23:00", "lần", 1, 1, "qr",
                new String[][]{
                        {"1", "Giai đoạn 1 – Làm quen", "Tuần 1", "1", "Báo thức nhắc tắt màn hình trước giờ ngủ 15 phút."},
                        {"2", "Giai đoạn 2 – Hình thành", "Tuần 2", "1", "Bật chặn app giải trí sau 22:30 và quét QR đầu giường."},
                        {"3", "Giai đoạn 3 – Ổn định", "Tuần 3–4", "1", "Duy trì giờ ngủ ổn định cả cuối tuần."},
                        {"4", "Giai đoạn 4 – Phát triển", "Sau 30 ngày", "1", "Kết hợp thức dậy 6:00 AM để tối ưu nhịp sinh học."}
                }));

        list.add(makeBp("bp_coding", "Lộ trình học lập trình mỗi ngày", "Code đều đặn để nâng trình thực chiến",
                "💻", "#F97316", "good", "Sự nghiệp", "Luyện lập trình", "phút", 15, 60, "photo",
                new String[][]{
                        {"1", "Giai đoạn 1 – Làm quen", "Tuần 1", "15", "Giải 1 bài tập nhỏ hoặc code 15 phút mỗi ngày."},
                        {"2", "Giai đoạn 2 – Hình thành", "Tuần 2", "30", "Code 30 phút mỗi ngày và đẩy tiến độ lên GitHub."},
                        {"3", "Giai đoạn 3 – Ổn định", "Tuần 3–4", "45", "Xây dựng mini-project thực tế 45 phút mỗi ngày."},
                        {"4", "Giai đoạn 4 – Phát triển", "Sau 30 ngày", "60", "Duy trì 60 phút deep-work và đọc tài liệu chuyên sâu."}
                }));

        return list;
    }

    private static BlueprintResponse.HabitBlueprint makeBp(
            String id, String title, String subtitle, String icon, String color,
            String habitType, String groupName, String defaultHabitName, String unit,
            double initTarget, double finalTarget, String proofType, String[][] stageData) {
        BlueprintResponse.HabitBlueprint bp = new BlueprintResponse.HabitBlueprint();
        bp.id = id;
        bp.title = title;
        bp.subtitle = subtitle;
        bp.icon = icon;
        bp.color = color;
        bp.habitType = habitType;
        bp.groupName = groupName;
        bp.defaultHabitName = defaultHabitName;
        bp.unit = unit;
        bp.initialTarget = initTarget;
        bp.finalTarget = finalTarget;
        bp.proofType = proofType;
        bp.stages = new ArrayList<>();
        for (String[] s : stageData) {
            BlueprintResponse.BlueprintStage st = new BlueprintResponse.BlueprintStage();
            st.stage = Integer.parseInt(s[0]);
            st.title = s[1];
            st.duration = s[2];
            st.targetValue = Double.parseDouble(s[3]);
            st.description = s[4];
            bp.stages.add(st);
        }
        return bp;
    }
}
