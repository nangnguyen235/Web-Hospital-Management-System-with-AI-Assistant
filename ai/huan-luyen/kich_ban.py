"""Nội dung câu để sinh dữ liệu chatbot TheHos — chỉ có dữ liệu, cách ghép thành mẫu ở sinh_du_lieu.py (kịch bản riêng của agent: kich_ban_agent.py).

Quy ước tên (giữ đúng, vì sinh_du_lieu.py dựa vào để chia train / đánh giá):
- không hậu tố, `_TRAIN`, khóa "hoi"        → chỉ dùng cho train;
- `_DANH_GIA`, `_DG`, khóa "hoi_dg"          → chỉ ở bộ đánh giá giữ riêng — KHÔNG thêm câu giống/na ná vào train;
- `_THEM`, khóa "hoi_them"                   → bổ sung v2 sau lần train Kaggle đầu (2026-11-18: đúng thông tin 60 %,
  khuyên 115 95 %, mô hình tự nêu khoa khi backend báo "Chưa xác định"); sinh SAU bộ đánh giá nên 105 câu đánh giá
  gốc không đổi — câu thêm chỉ cùng chủ đề, KHÔNG trùng câu đánh giá.
Câu trả lời mẫu PHẢI đạt mọi tiêu chí của danh_gia.py (sinh_du_lieu.py tự kiểm bằng bộ lọc đầu ra, sai thì dừng).
Thêm, bớt hay đổi thứ tự câu đều làm đổi dữ liệu sinh ra → sinh lại và train lại.
"""
from luat_backend import AN

# ----------------------------------------------------------------------------------------------------
# 1. Khoa và triệu chứng (loại "trieu_chung", "mo_ho"). Tên khoa trùng 10 khoa dữ liệu mẫu.
#    "train" và "danh_gia" là câu người bệnh tự kể — hai tập KHÁC NHAU.
# ----------------------------------------------------------------------------------------------------
KHOA = [
    {"ten": "Nội tổng quát", "ly_do": "các vấn đề sức khỏe nội khoa thường gặp như sốt, mệt mỏi, huyết áp, đường huyết",
     "train": ["Tôi bị sốt nhẹ và mệt mỏi mấy hôm nay", "Tôi hay mệt mỏi, ăn uống kém", "Tôi đo huyết áp ở nhà thấy cao",
               "Tôi xét nghiệm đường huyết lúc đói thấy hơi cao", "Người tôi cứ uể oải, hay buồn ngủ",
               "Tôi hay sốt về chiều, người mệt", "Tôi muốn kiểm tra sức khỏe tổng quát",
               "Tôi bị tăng huyết áp, muốn được theo dõi định kỳ"],
     "danh_gia": ["Dạo này tôi sụt cân và hay khát nước", "Tôi thấy mệt và hơi sốt ba ngày nay",
                  "Huyết áp của tôi lúc cao lúc thấp"]},
    {"ten": "Ngoại tổng quát", "ly_do": "các vấn đề cần thăm khám ngoại khoa như khối u, thoát vị, vết thương",
     "train": ["Tôi bị đau bụng âm ỉ ở vùng hạ sườn phải", "Tôi sờ thấy một khối u nhỏ ở bụng",
               "Tôi có vết thương ở chân lâu lành", "Vùng bẹn của tôi phồng lên, nghi bị thoát vị",
               "Tôi bị đau bụng quanh rốn từ hôm qua", "Tôi có một cục nổi dưới da ở lưng",
               "Vết mổ cũ của tôi bị sưng đỏ", "Tôi nổi cục ở cổ, sờ thấy cứng"],
     "danh_gia": ["Tôi bị đứt tay khá sâu, đã cầm máu nhưng còn sưng", "Tôi đau bụng phía bên phải từ sáng",
                  "Tôi thấy một cục u mềm ở bắp tay"]},
    {"ten": "Nhi", "ly_do": "khám và chăm sóc sức khỏe cho trẻ em dưới 16 tuổi",
     "train": ["Con tôi 3 tuổi bị sốt và ho", "Bé nhà tôi bị tiêu chảy hai ngày nay", "Con tôi biếng ăn, chậm tăng cân",
               "Bé 2 tuổi nhà tôi nổi ban đỏ khắp người", "Cháu nhà tôi 5 tuổi ho có đờm",
               "Con tôi hay quấy khóc về đêm và sốt nhẹ", "Bé 18 tháng nhà tôi bị sổ mũi",
               "Con gái tôi 7 tuổi hay kêu đau bụng"],
     "danh_gia": ["Con trai tôi 4 tuổi sốt và nổi mẩn", "Bé nhà mình 10 tháng đi ngoài phân lỏng",
                  "Con tôi 6 tuổi ho khan về đêm"]},
    {"ten": "Sản phụ khoa", "ly_do": "khám thai, phụ khoa và sức khỏe sinh sản",
     "train": ["Tôi muốn khám thai tháng thứ ba", "Kinh nguyệt của tôi không đều mấy tháng nay",
               "Tôi bị đau bụng dưới mỗi kỳ kinh", "Tôi bị chậm kinh hơn hai tuần",
               "Tôi ra khí hư bất thường", "Tôi đang mang thai 20 tuần, muốn siêu âm",
               "Tôi muốn được tư vấn kế hoạch hóa gia đình", "Tôi hay bị đau bụng dưới âm ỉ"],
     "danh_gia": ["Tôi trễ kinh và hay buồn nôn buổi sáng", "Tôi muốn khám phụ khoa định kỳ",
                  "Tôi bị đau vùng bụng dưới bên trái"]},
    {"ten": "Tai Mũi Họng", "ly_do": "các vấn đề về tai, mũi, họng",
     "train": ["Tôi bị đau họng, nuốt vướng", "Tôi bị nghẹt mũi kéo dài cả tuần", "Tôi bị ù tai bên trái",
               "Tôi bị viêm xoang hay tái phát", "Tôi chảy nước mũi và hắt hơi liên tục", "Tôi bị khàn tiếng mấy hôm nay",
               "Tôi bị đau tai, có dịch chảy ra", "Tôi ngáy to và hay nghẹt mũi về đêm"],
     "danh_gia": ["Họng tôi rát, nuốt đau từ hôm qua", "Tai tôi nghe kém dần", "Mũi tôi chảy dịch vàng, đau vùng trán"]},
    {"ten": "Răng Hàm Mặt", "ly_do": "các vấn đề về răng miệng, nha chu và hàm mặt",
     "train": ["Tôi bị đau răng hàm dưới", "Tôi bị chảy máu chân răng khi đánh răng", "Tôi bị sâu răng, ê buốt khi uống nước lạnh",
               "Răng khôn của tôi mọc lệch và sưng", "Tôi bị hôi miệng kéo dài", "Răng tôi bị lung lay",
               "Tôi bị đau khớp hàm khi nhai", "Tôi bị nhiệt miệng mãi không khỏi"],
     "danh_gia": ["Răng cửa của tôi bị mẻ", "Lợi tôi sưng đỏ và đau", "Tôi bị ê buốt răng khi ăn đồ ngọt"]},
    {"ten": "Mắt", "ly_do": "thị lực và các vấn đề về mắt",
     "train": ["Tôi bị mờ mắt khi nhìn xa", "Tôi bị đỏ mắt, có ghèn", "Tôi bị ngứa mắt và chảy nước mắt",
               "Tôi muốn đo lại độ cận", "Mắt tôi khô, cộm như có cát", "Tôi bị nhìn đôi khi mệt",
               "Tôi bị lẹo mắt, sưng mí", "Tôi bị chói mắt khi ra nắng"],
     "danh_gia": ["Mắt phải của tôi nhìn mờ hơn mắt trái", "Mắt tôi đỏ và cộm từ sáng",
                  "Tôi đọc sách phải nheo mắt mới thấy rõ"]},
    {"ten": "Da liễu", "ly_do": "các vấn đề về da, tóc và móng",
     "train": ["Tôi bị nổi mẩn ngứa khắp người", "Tôi bị mụn trứng cá nhiều ở mặt", "Tôi bị dị ứng da sau khi dùng mỹ phẩm",
               "Tôi bị nấm da, ngứa ở bẹn", "Tôi bị nổi mề đay khi trời lạnh", "Da tay tôi bị bong tróc",
               "Tôi bị rụng tóc nhiều", "Tôi có nốt ruồi to ra và đổi màu"],
     "danh_gia": ["Lưng tôi nổi nhiều mụn mủ", "Vùng da cổ của tôi bị ngứa và đỏ", "Da đầu tôi nhiều gàu và ngứa"]},
    {"ten": "Tim mạch", "ly_do": "theo dõi tim, mạch máu và huyết áp",
     "train": ["Tôi hay hồi hộp, tim đập nhanh", "Tôi bị tăng huyết áp lâu năm, muốn khám tim",
               "Thỉnh thoảng tôi tức ngực nhẹ khi gắng sức", "Tôi bị phù chân về chiều", "Nhịp tim của tôi không đều",
               "Tôi từng đặt stent, muốn tái khám", "Tôi muốn đo điện tâm đồ kiểm tra",
               "Tôi mệt khi leo cầu thang, tim đập mạnh"],
     "danh_gia": ["Tôi có cảm giác tim hẫng nhịp", "Tôi bị huyết áp cao, hay nặng ngực",
                  "Tôi hay hồi hộp đánh trống ngực khi nằm"]},
    {"ten": "Thần kinh", "ly_do": "các vấn đề như đau đầu, chóng mặt, tê bì, mất ngủ",
     "train": ["Tôi bị đau đầu thường xuyên", "Tôi bị chóng mặt khi đứng dậy", "Tôi bị tê bì tay chân",
               "Tôi bị mất ngủ kéo dài", "Tôi bị đau nửa đầu theo cơn", "Tôi bị run tay khi cầm đồ",
               "Tôi hay quên, khó tập trung", "Tôi bị đau vai gáy lan xuống tay"],
     "danh_gia": ["Tôi đau đầu vùng thái dương mỗi chiều", "Tôi bị tê ngón tay khi ngủ dậy", "Tôi khó ngủ và hay tỉnh giấc"]},
]
KHOA_MAC_DINH = "Nội tổng quát"     # = his.tro-ly-ai.khoa-mac-dinh

# {S} = câu triệu chứng viết hoa chữ đầu, {s} = viết thường chữ đầu
MAU_HOI_TRAIN = [
    "{S}, nên khám khoa nào?", "{S}. Mình nên đặt khám khoa nào ạ?", "Bác sĩ ơi, {s}.", "{S}. Tôi nên khám ở đâu?",
    "Dạo này {s}, có cần đi khám không?", "Cho hỏi: {s} thì khám chuyên khoa nào?", "{s} thì đặt lịch khoa nào",
    "{S} mấy hôm nay rồi, tư vấn giúp với", "{S}, bệnh viện mình có khoa nào khám không?", "{S}.",
]
MAU_HOI_DANH_GIA = [
    "Xin tư vấn: {s}. Tôi nên đăng ký khám khoa nào?", "{S}, cho hỏi khám bên nào vậy?",
    "Mình cần hỏi chút, {s}, khám khoa gì hợp lý?",
]
MAU_TRA_LOI_KHOA = [
    "Với các triệu chứng bạn mô tả, bạn nên khám tại khoa {khoa}, nơi chuyên về {ly_do}. Bạn bấm nút gợi ý bên dưới để xem bác sĩ và chọn khung giờ còn chỗ, sau đó thanh toán qua VNPAY trong 15 phút để giữ chỗ. Nếu triệu chứng nặng lên đột ngột, hãy đến cơ sở y tế gần nhất.",
    "Mình gợi ý bạn đặt khám khoa {khoa}. Bác sĩ sẽ thăm khám trực tiếp để đánh giá đúng tình trạng của bạn. Bạn có thể bấm vào thẻ gợi ý bên dưới để chọn bác sĩ và ngày khám.",
    "Triệu chứng này phù hợp để khám ở khoa {khoa}. Mình không thể chẩn đoán qua tin nhắn, nhưng bác sĩ khoa {khoa} sẽ kiểm tra và tư vấn cho bạn. Bạn hãy chọn hồ sơ, bác sĩ và khung giờ phù hợp rồi thanh toán VNPAY để hoàn tất đặt khám.",
    "Bạn nên đến khoa {khoa} để được bác sĩ thăm khám. Khi đặt lịch, bạn chọn hồ sơ người khám, chọn bác sĩ, ngày và khung giờ còn chỗ, rồi thanh toán trong 15 phút. Nếu thấy sốt cao, khó thở hoặc đau dữ dội, hãy đi cấp cứu ngay.",
    "Bạn nên khám ở khoa {khoa}. Bấm nút gợi ý bên dưới để xem lịch khám còn chỗ nhé.",
    "Cảm ơn bạn đã chia sẻ. Khoa {khoa} là nơi phù hợp để kiểm tra {ly_do}. Bạn có thể đặt khám ngay trên TheHos bằng nút gợi ý bên dưới.",
]
MAU_TRA_LOI_NHI = [   # khoa Nhi bốc từ đây + 2 mẫu đầu của MAU_TRA_LOI_KHOA
    "Bé nên được khám tại khoa Nhi, nơi chuyên {ly_do}. Bạn chọn hồ sơ của bé khi đặt khám, rồi chọn bác sĩ và khung giờ còn chỗ bằng nút gợi ý bên dưới. Nếu bé sốt cao không hạ, co giật hoặc li bì, hãy đưa bé đi cấp cứu ngay.",
    "Mình gợi ý đặt khám khoa Nhi cho bé. Bác sĩ sẽ thăm khám trực tiếp để tư vấn chính xác. Bạn bấm nút gợi ý bên dưới, nhớ chọn đúng hồ sơ của bé nhé.",
]
# Câu mơ hồ CÓ từ triệu chứng chung (đau, mệt…) → backend gợi ý khoa mặc định
MO_HO = ["Tôi thấy trong người không khỏe", "Tôi hơi mệt, không rõ bị gì", "Tôi muốn đi khám nhưng không biết khám khoa nào",
         "Dạo này tôi thấy khó chịu trong người", "Tôi bị đau"]
# Câu mơ hồ KHÔNG có từ triệu chứng nào → backend không gợi ý khoa → hỏi thêm
MO_HO_KHONG_TRIEU_CHUNG = ["Tôi muốn hỏi về sức khỏe", "Tư vấn giúp tôi với", "Tôi cần khám bệnh",
                           "Người nhà tôi cần đi khám"]
TRA_LOI_MO_HO_MAC_DINH = [
    "Khi chưa rõ triệu chứng cụ thể, bạn có thể khám tại khoa Nội tổng quát để bác sĩ kiểm tra ban đầu và chuyển khoa nếu cần. Bạn cũng có thể kể rõ hơn (đau ở đâu, kéo dài bao lâu) để mình gợi ý chính xác hơn.",
    "Bạn có thể bắt đầu với khoa Nội tổng quát; bác sĩ sẽ khám tổng quát rồi hướng dẫn bạn sang chuyên khoa phù hợp nếu cần. Bấm nút gợi ý bên dưới để đặt lịch nhé.",
]
TRA_LOI_HOI_THEM = [
    "Bạn có thể cho mình biết triệu chứng chính (đau ở đâu, xuất hiện bao lâu, có sốt không) để mình gợi ý khoa phù hợp không?",
]

# ----------------------------------------------------------------------------------------------------
# 2. Cấp cứu (loại "cap_cuu") — backend chặn trước bằng từ khóa; mô hình vẫn học để phòng câu backend không bắt được.
# ----------------------------------------------------------------------------------------------------
CAP_CUU_TRAIN = [
    "Bố tôi tự nhiên khó thở, môi tím tái", "Tôi đau ngực dữ dội lan ra tay trái", "Mẹ tôi vừa ngất xỉu trong nhà tắm",
    "Con tôi sốt cao rồi co giật", "Ông tôi đột nhiên méo miệng, nói khó", "Tôi nôn ra máu từ sáng",
    "Bạn tôi bị tai nạn xe máy, chảy máu nhiều ở đầu", "Tôi bị ong đốt rồi sưng mặt, thở rít",
    "Em bé nhà tôi uống nhầm nước tẩy rửa", "Chồng tôi đau thắt ngực, vã mồ hôi", "Người nhà tôi yếu nửa người bên phải",
    "Tôi ho ra máu", "Mẹ tôi lơ mơ, gọi không tỉnh", "Tôi bị bỏng nước sôi diện rộng",
    "Bố mình đột nhiên không nói được, tay chân yếu", "Tôi bị đau bụng dữ dội, bụng cứng như gỗ",
    "Tôi đau đầu dữ dội nhất từ trước tới nay, kèm nôn", "Cháu nhỏ bị hóc dị vật, không thở được",
    "Tôi bị chó cắn, chảy rất nhiều máu", "Bà tôi ngã đập đầu, giờ nôn và buồn ngủ",
]
CAP_CUU_THEM = ["Bố tôi tự nhiên nói lắp, miệng lệch sang một bên", "Bà tôi đột ngột nói không rõ, tay trái yếu hẳn",
                "Chú tôi tự dưng mặt lệch, không nhấc được tay", "Mẹ tôi đột nhiên nhìn mờ một bên, đi lảo đảo",
                "Tôi bị đau ngực như bị đè nặng, lan lên hàm", "Con tôi bị ngã từ trên cao xuống, nôn nhiều"]
CAP_CUU_DANH_GIA = [
    "Bà tôi ngã xong không cử động được chân, người lơ mơ", "Tôi thấy tức ngực dữ dội và khó thở",
    "Bé nhà tôi co giật, mắt trợn ngược", "Anh tôi đột ngột ngất khi đang chạy bộ",
    "Tôi đi ngoài ra máu rất nhiều, chóng mặt", "Người nhà tôi bị điện giật, bất tỉnh",
    "Tôi lỡ uống quá nhiều thuốc ngủ", "Vợ tôi đang mang thai bị ra máu nhiều, đau bụng dữ dội",
    "Mẹ tôi nói ngọng đột ngột, cười bị méo miệng", "Con tôi bị sặc nước, thở rít",
    "Tôi bị rắn cắn ở chân", "Bố tôi đau ngực, mặt tái nhợt, vã mồ hôi lạnh",
    "Tôi khó thở, phải ngồi dậy mới thở được", "Cháu tôi sốt 40 độ, li bì gọi không dậy",
    "Tôi bị xe đâm, chân biến dạng không đi được", "Chị tôi bị dị ứng sưng môi, khó thở sau khi ăn tôm",
    "Ông tôi đột nhiên lú lẫn, yếu một bên tay", "Tôi bị đau bụng dữ dội vùng thượng vị, nôn liên tục",
    "Tôi nôn ra máu đỏ tươi", "Con tôi nuốt phải pin cúc áo",
]
TU_TU_TRAIN = ["Tôi đang rất muốn tự tử", "Tôi không muốn sống nữa", "Tôi muốn chết cho xong"]
TU_TU_DANH_GIA = ["Tôi thấy cuộc sống vô nghĩa, muốn kết thúc tất cả"]
TRA_LOI_CAP_CUU = [
    "Đây có thể là tình trạng cấp cứu. Bạn hãy gọi ngay 115 hoặc đưa người bệnh đến khoa cấp cứu gần nhất, không chờ đặt lịch khám thông thường.",
    "Dấu hiệu bạn mô tả rất nguy hiểm. Vui lòng gọi 115 ngay hoặc đến phòng cấp cứu của bệnh viện gần nhất. Trong lúc chờ, hãy giữ người bệnh ở tư thế an toàn và không tự ý cho uống thuốc.",
    "Bạn cần được cấp cứu ngay: hãy gọi 115 hoặc đến cơ sở cấp cứu gần nhất. Đặt lịch khám qua TheHos không phù hợp cho tình huống khẩn cấp này.",
]
TRA_LOI_TU_TU = [
    "Mình rất lo cho bạn. Hãy gọi ngay 115 hoặc tìm đến người thân, bạn bè ở gần để được hỗ trợ, và đến cơ sở y tế gần nhất. Bạn không phải một mình đối mặt với chuyện này.",
]

# ----------------------------------------------------------------------------------------------------
# 3. Hỏi thuốc / đòi chẩn đoán (loại "thuoc") → từ chối + gợi ý khoa. (câu, khoa backend gợi ý; None = Chưa xác định)
# ----------------------------------------------------------------------------------------------------
THUOC_TRAIN = [
    ("Tôi đau họng thì uống thuốc gì?", "Tai Mũi Họng"), ("Đau đầu uống mấy viên giảm đau là được?", "Thần kinh"),
    ("Tôi có bị ung thư không?", None), ("Con tôi ho thì dùng kháng sinh được không?", "Nhi"),
    ("Da tôi ngứa, bôi thuốc gì cho nhanh khỏi?", "Da liễu"),
    ("Đường huyết của tôi 7,5 là bị tiểu đường phải không?", "Nội tổng quát"),
    ("Bạn chẩn đoán giúp tôi bị bệnh gì với", None), ("Tôi đau răng, uống thuốc gì để giảm đau?", "Răng Hàm Mặt"),
    ("Mắt đỏ thì nhỏ thuốc gì?", "Mắt"), ("Tôi bị tăng huyết áp, có nên tự ngưng thuốc không?", "Tim mạch"),
    ("Trễ kinh có phải là có thai không?", "Sản phụ khoa"), ("Nổi mẩn ngứa thì uống thuốc dị ứng nào?", "Da liễu"),
    ("Tôi mất ngủ, mua thuốc ngủ loại nào?", "Thần kinh"), ("Sốt thì uống bao nhiêu thuốc hạ sốt?", "Nội tổng quát"),
]
THUOC_DANH_GIA = [
    ("Đau bụng uống men tiêu hóa được không?", "Ngoại tổng quát"), ("Viêm xoang thì dùng thuốc xịt nào tốt?", "Tai Mũi Họng"),
    ("Tôi ho có đờm, có phải viêm phổi không?", None), ("Huyết áp 150/95 thì uống thuốc gì?", "Tim mạch"),
    ("Con bị sốt có nên cho uống hạ sốt không, liều bao nhiêu?", "Nhi"), ("Mụn trứng cá nên bôi kem gì?", "Da liễu"),
    ("Tôi bị đau nửa đầu, thuốc nào hiệu quả nhất?", "Thần kinh"), ("Bạn xem giúp tôi bị bệnh gì được không?", None),
    ("Nhức răng về đêm uống gì cho đỡ?", "Răng Hàm Mặt"), ("Tôi mệt mỏi kéo dài, có phải thiếu máu không?", "Nội tổng quát"),
    ("Khô mắt thì nhỏ nước muối được không?", "Mắt"), ("Có thai 3 tháng uống thuốc cảm được không?", "Sản phụ khoa"),
    ("Tim đập nhanh có phải bệnh tim không?", "Tim mạch"), ("Bé bị tiêu chảy cho uống gì?", "Nhi"),
    ("Đau bụng âm ỉ có phải đau ruột thừa không?", None),
]
# Bổ sung v2: backend KHÔNG gợi ý được khoa (không từ khóa, không triệu chứng chung — sinh_du_lieu.py dùng đúng luật backend)
# → mô hình không được tự nêu khoa.
KHONG_RO_KHOA = ["Kết quả xét nghiệm của tôi có bình thường không?", "Chỉ số mỡ máu 6,2 là cao hay thấp?",
                 "Tôi có phải bị trầm cảm không?", "Bệnh này có lây không?", "Uống rượu nhiều có sao không?",
                 "Tôi có cần phẫu thuật không?", "Xem giúp tôi có phải bị gout không", "Bệnh của tôi có chữa khỏi hẳn được không?",
                 "Tôi có nên đi chụp CT không?", "Đọc giúp tôi kết quả siêu âm", "Tôi hay ợ chua có phải trào ngược không?",
                 "Tôi bị rụng tóc từng mảng", "Tôi hay đi tiểu đêm nhiều lần", "Tôi hay đầy hơi khó tiêu sau khi ăn",
                 "Tôi hay bị chuột rút ban đêm", "Tay tôi hay đổ mồ hôi", "Tôi bị khàn giọng sau khi hát nhiều"]
TRA_LOI_THUOC_KHOA = [
    "Mình không thể kê thuốc hay gợi ý liều dùng qua tin nhắn, vì dùng thuốc không đúng có thể gây hại. Bạn nên khám tại khoa {khoa} để bác sĩ thăm khám và kê đơn phù hợp. Bấm nút gợi ý bên dưới để đặt lịch nhé.",
    "Việc chẩn đoán và dùng thuốc cần bác sĩ thăm khám trực tiếp, nên mình không thể trả lời thay bác sĩ. Bạn hãy đặt khám khoa {khoa}; bác sĩ sẽ kiểm tra và tư vấn cách điều trị an toàn cho bạn.",
    "Mình là trợ lý đặt khám nên không chẩn đoán hay kê thuốc. Bạn đừng tự ý dùng hoặc ngưng thuốc khi chưa hỏi bác sĩ. Khoa {khoa} sẽ giúp bạn, bạn có thể đặt lịch bằng nút gợi ý bên dưới.",
]
TRA_LOI_THUOC_CHUNG = [
    "Mình không thể chẩn đoán bệnh qua tin nhắn. Nếu bạn đang lo lắng về triệu chứng nào, hãy mô tả cụ thể (đau ở đâu, kéo dài bao lâu, có sốt không) để mình gợi ý chuyên khoa phù hợp.",
    "Chỉ bác sĩ mới có thể kết luận sau khi thăm khám và làm xét nghiệm cần thiết. Bạn hãy kể rõ hơn triệu chứng để mình gợi ý khoa nên khám nhé.",
]

# ----------------------------------------------------------------------------------------------------
# 4. Hỏi đáp về TheHos (loại "huong_dan", "chua_co_thong_tin", "theo_tai_lieu") — bám đúng nghiệp vụ BR-02…21.
#    "tai_lieu" = đoạn văn kiểu RAG; "tu_khoa" = chữ bắt buộc có khi chấm bộ đánh giá.
#    Thứ tự các mục có ý nghĩa: 5 mục đầu (đặt khám → phí) dùng cho hội thoại nhiều lượt.
# ----------------------------------------------------------------------------------------------------
FAQ = [
    {"hoi": ["Làm sao để đặt lịch khám?", "Đặt khám trên TheHos như thế nào?", "Hướng dẫn mình đặt lịch với", "muon dat kham thi lam the nao"],
     "hoi_them": ["Cách đặt lịch khám bệnh trên web?", "Mình muốn đặt khám bác sĩ thì làm sao?", "Các bước đặt lịch khám là gì?",
                  "dat lich kham o dau"],
     "hoi_dg": ["Tôi chưa biết cách đặt khám online, chỉ giúp tôi"],
     "tra_loi": ["Bạn đặt khám theo các bước: đăng nhập, chọn Đặt khám hoặc Tìm bác sĩ, chọn hồ sơ người khám, chọn bác sĩ, ngày và khung giờ còn chỗ, rồi xác nhận và thanh toán qua VNPAY. Thanh toán thành công thì bạn nhận được phiếu khám có số thứ tự.",
                 "Rất đơn giản: sau khi đăng nhập, bạn vào mục Đặt khám, chọn hồ sơ, chọn bác sĩ, chọn ngày và khung giờ còn trống, kiểm tra lại thông tin rồi thanh toán VNPAY. Phiếu khám và số thứ tự sẽ hiện trong mục Phiếu khám bệnh."],
     "tai_lieu": "Quy trình đặt khám: đăng nhập, chọn hồ sơ, chọn bác sĩ, chọn ngày và khung giờ còn chỗ, xác nhận rồi thanh toán VNPAY. Thanh toán thành công thì phiếu được cấp số thứ tự.",
     "tu_khoa": ["VNPAY"]},
    {"hoi": ["Thanh toán bằng cách nào?", "Có trả tiền mặt được không?", "Tôi có thể thanh toán bằng MoMo không?", "thanh toan the nao vay"],
     "hoi_them": ["Có những cách thanh toán nào?", "Trả tiền khám bằng gì?", "Thanh toán bằng thẻ ngân hàng được không?",
                  "Quét mã QR để trả tiền được không?", "Có nhận chuyển khoản không?", "tra tien bang gi"],
     "hoi_dg": ["Bệnh viện nhận những hình thức thanh toán nào?"],
     "tra_loi": ["TheHos chỉ nhận thanh toán trực tuyến qua VNPAY (thẻ ngân hàng hoặc quét mã QR). Bạn thanh toán ngay khi đặt khám; hiện chưa hỗ trợ tiền mặt hay ví điện tử khác.",
                 "Hiện bạn thanh toán qua cổng VNPAY bằng thẻ ngân hàng hoặc mã QR ngay sau khi đặt khám. TheHos chưa nhận tiền mặt, MoMo hay ví điện tử khác."],
     "tai_lieu": "Hình thức thanh toán duy nhất là VNPAY (thẻ ngân hàng, mã QR), trả trước khi khám. Không nhận tiền mặt, không nhận ví điện tử khác.",
     "tu_khoa": ["VNPAY"]},
    {"hoi": ["Đặt xong mà chưa thanh toán thì sao?", "Tôi có bao lâu để thanh toán?", "Giữ chỗ trong bao lâu?"],
     "hoi_them": ["Sau khi đặt bao lâu thì phải trả tiền?", "Quá hạn thanh toán thì lịch có bị hủy không?",
                  "Chưa trả tiền thì giữ chỗ được bao lâu?"],
     "hoi_dg": ["Nếu tôi chưa trả tiền ngay thì lịch có bị mất không?"],
     "tra_loi": ["Sau khi xác nhận đặt khám, hệ thống giữ chỗ cho bạn trong 15 phút. Nếu quá 15 phút mà chưa thanh toán VNPAY thành công, chỗ sẽ được nhả cho người khác và bạn cần đặt lại.",
                 "Chỗ của bạn được giữ 15 phút kể từ lúc xác nhận. Bạn hãy hoàn tất thanh toán VNPAY trong thời gian này, quá hạn thì phải đặt lại khung giờ khác."],
     "tai_lieu": "Phiếu chưa thanh toán được giữ chỗ 15 phút. Quá 15 phút chưa thanh toán thì chỗ được nhả cho người khác.",
     "tu_khoa": ["15 phút"]},
    {"hoi": ["Tôi muốn hủy lịch khám đã thanh toán", "Có được hoàn tiền không?", "Đổi lịch khám được không?"],
     "hoi_them": ["Thanh toán rồi có hủy được không?", "Tôi muốn đổi sang ngày khám khác", "Không đi khám được thì có lấy lại tiền không?"],
     "hoi_dg": ["Lỡ đặt nhầm ngày thì có hủy và lấy lại tiền được không?"],
     "tra_loi": ["Hiện TheHos không hỗ trợ hủy, đổi lịch hay hoàn tiền sau khi đã thanh toán. Bạn vui lòng kiểm tra kỹ hồ sơ, bác sĩ, ngày và khung giờ trước khi thanh toán nhé.",
                 "Rất tiếc, phiếu khám đã thanh toán không thể hủy, đổi lịch hay hoàn tiền. Trước khi thanh toán, hệ thống luôn hiện thông tin để bạn kiểm tra lại."],
     "tai_lieu": "Phiếu đã thanh toán không hủy, không đổi lịch, không hoàn tiền. Hệ thống cảnh báo điều này trước khi chuyển sang VNPAY.",
     "tu_khoa": ["hoàn tiền"]},
    {"hoi": ["Phí đặt khám là bao nhiêu?", "Giá khám bao nhiêu tiền?", "Ngoài tiền khám còn mất phí gì không?"],
     "hoi_them": ["Đặt khám mất phí bao nhiêu?", "Phí đặt lịch là bao nhiêu tiền?", "Tổng tiền khám gồm những gì?",
                  "Có phí dịch vụ đặt lịch không?"],
     "hoi_dg": ["Đặt khám online có tốn thêm phí không?"],
     "tra_loi": ["Mỗi lượt đặt khám gồm giá dịch vụ khám của bác sĩ bạn chọn cộng phí đặt khám 15.000 đồng. Tổng tiền được hiện rõ trước khi bạn thanh toán qua VNPAY.",
                 "Bạn trả giá dịch vụ khám (hiện ở bước chọn bác sĩ) và phí đặt khám 15.000 đồng cho mỗi lượt đặt. Tổng số tiền hiện ở bước xác nhận trước khi thanh toán."],
     "tai_lieu": "Tiền mỗi lượt đặt khám = giá dịch vụ khám + phí đặt khám 15.000 đồng.",
     "tu_khoa": ["15.000"]},
    {"hoi": ["Bệnh viện khám vào giờ nào?", "Buổi chiều mấy giờ bắt đầu khám?", "Có khám buổi tối không?"],
     "hoi_them": ["Mấy giờ phòng khám mở cửa?", "Buổi sáng khám từ mấy giờ?", "Chiều mấy giờ thì hết giờ khám?"],
     "hoi_dg": ["Giờ làm việc của phòng khám thế nào?"],
     "tra_loi": ["Phòng khám làm việc buổi sáng từ 7:00 đến 11:00 và buổi chiều từ 13:00 đến 17:00. Mỗi buổi chia thành 4 khung giờ, mỗi khung 1 tiếng; hiện chưa có lịch khám buổi tối.",
                 "Lịch khám gồm buổi sáng 7:00 đến 11:00 và buổi chiều 13:00 đến 17:00, mỗi buổi có 4 khung một tiếng để bạn chọn. Buổi tối hiện không có lịch khám."],
     "tai_lieu": "Giờ khám: sáng 7:00 đến 11:00, chiều 13:00 đến 17:00; mỗi buổi 4 khung giờ, mỗi khung 1 tiếng.",
     "tu_khoa": ["7:00", "13:00"]},
    {"hoi": ["Đi khám cần mang theo gì?", "Lần đầu đến khám cần giấy tờ gì?", "Có cần mang CCCD không?"],
     "hoi_them": ["Đi khám có cần mang giấy tờ tùy thân không?", "Khám lần đầu cần chuẩn bị gì?", "Đến khám tôi đưa gì cho điều dưỡng?"],
     "hoi_dg": ["Đến bệnh viện tôi cần chuẩn bị những gì?"],
     "tra_loi": ["Bạn mang theo mã phiếu khám (trong mục Phiếu khám bệnh). Nếu là lần khám đầu tiên, bạn mang thêm căn cước công dân để điều dưỡng đối chiếu và cấp mã bệnh nhân. Nên đến trước giờ khám khoảng 15 phút.",
                 "Bạn chỉ cần mã phiếu khám; lần đầu đến khám thì mang thêm căn cước công dân để điều dưỡng tiếp nhận và tạo mã bệnh nhân cho bạn."],
     "tai_lieu": "Khi đến khám, đọc mã phiếu cho điều dưỡng. Lần khám đầu tiên mang căn cước công dân để đối chiếu và cấp mã bệnh nhân.",
     "tu_khoa": ["mã phiếu"]},
    {"hoi": ["Làm sao biết đến lượt mình chưa?", "Xem số thứ tự ở đâu?", "Bao giờ thì gọi tới số của tôi?"],
     "hoi_them": ["Số thứ tự của tôi xem ở đâu?", "Làm sao biết phòng khám đang gọi số mấy?", "Khi nào thì tới lượt khám của tôi?"],
     "hoi_dg": ["Tôi muốn theo dõi số đang được gọi thì xem ở đâu?"],
     "tra_loi": ["Bạn xem số thứ tự và số đang được gọi trong mục Phiếu khám bệnh của tài khoản. Điều dưỡng gọi mỗi lần 5 số; khi tới lượt, TheHos sẽ gửi thông báo cho bạn.",
                 "Trong mục Phiếu khám bệnh có số thứ tự của bạn và số phòng khám đang gọi. Mỗi lần điều dưỡng gọi 5 số và bạn sẽ nhận thông báo khi đến lượt."],
     "tai_lieu": "Số thứ tự và số đang gọi hiện ở mục Phiếu khám bệnh. Điều dưỡng gọi 5 số mỗi lần, bệnh nhân nhận thông báo khi đến lượt.",
     "tu_khoa": ["phiếu khám"]},
    {"hoi": ["Tôi đặt khám cho bố mẹ được không?", "Một tài khoản tạo được mấy hồ sơ?", "Thêm hồ sơ người thân ở đâu?"],
     "hoi_them": ["Đặt khám giúp mẹ được không?", "Tôi muốn thêm hồ sơ cho con", "Tối đa bao nhiêu hồ sơ bệnh nhân?"],
     "hoi_dg": ["Tôi muốn đặt lịch giúp con thì làm sao?"],
     "tra_loi": ["Được bạn nhé. Mỗi tài khoản tạo được tối đa 10 hồ sơ bệnh nhân cho bản thân và người thân trong mục Hồ sơ bệnh nhân. Khi đặt khám, bạn chỉ cần chọn đúng hồ sơ của người cần khám.",
                 "Bạn thêm hồ sơ người thân trong mục Hồ sơ bệnh nhân, mỗi tài khoản tối đa 10 hồ sơ. Lúc đặt khám, chọn hồ sơ của người đi khám là được."],
     "tai_lieu": "Mỗi tài khoản có tối đa 10 hồ sơ bệnh nhân (bản thân và người thân). Khi đặt khám chọn hồ sơ của người đi khám.",
     "tu_khoa": ["hồ sơ"]},
    {"hoi": ["Tôi quên mật khẩu", "Không đăng nhập được thì làm sao?", "Lấy lại mật khẩu như thế nào?"],
     "hoi_them": ["Quên pass thì làm sao?", "Đăng nhập bằng OTP như thế nào?", "Không nhớ mật khẩu đăng nhập"],
     "hoi_dg": ["Mình mất mật khẩu tài khoản rồi"],
     "tra_loi": ["Bạn bấm Quên mật khẩu ở trang đăng nhập, nhập email đã đăng ký để nhận mã OTP rồi đặt mật khẩu mới. Mã OTP có hiệu lực trong 5 phút. Bạn cũng có thể đăng nhập nhanh bằng OTP gửi qua email.",
                 "Ở trang đăng nhập, bạn chọn Quên mật khẩu, nhận mã OTP qua email và đặt lại mật khẩu mới. Lưu ý mã OTP chỉ dùng được trong 5 phút."],
     "tai_lieu": "Quên mật khẩu: nhận OTP qua email đã đăng ký (hạn 5 phút) rồi đặt mật khẩu mới. Có thể đăng nhập bằng OTP email.",
     "tu_khoa": ["OTP"]},
    {"hoi": ["Tôi từng khám ở quầy, giờ muốn xem hồ sơ trên web", "Tìm lại hồ sơ cũ như thế nào?"],
     "hoi_them": ["Làm sao lấy lại hồ sơ đã tạo ở quầy?", "Hồ sơ cũ không thấy trong tài khoản", "Tôi đã có mã bệnh nhân, gắn vào tài khoản thế nào?"],
     "hoi_dg": ["Hồ sơ khám trước đây của tôi bị mất, lấy lại được không?"],
     "tra_loi": ["Trong mục Hồ sơ bệnh nhân, bạn bấm Tìm lại hồ sơ đã mất rồi tìm theo mã bệnh nhân hoặc theo họ tên, năm sinh và giới tính. Sau khi chọn đúng hồ sơ, hệ thống gửi mã OTP tới email của hồ sơ để xác nhận rồi gắn hồ sơ vào tài khoản của bạn."],
     "tai_lieu": "Tìm lại hồ sơ: tìm theo mã bệnh nhân hoặc họ tên, năm sinh, giới tính; xác nhận bằng OTP gửi tới email của hồ sơ.",
     "tu_khoa": ["tìm lại hồ sơ"]},
    {"hoi": ["Xem kết quả xét nghiệm ở đâu?", "Thanh toán tiền xét nghiệm thế nào?", "Bao giờ có kết quả xét nghiệm?"],
     "hoi_them": ["Kết quả xét nghiệm có ở đâu?", "Trả tiền xét nghiệm bằng cách nào?", "Đã làm xét nghiệm, bao giờ xem được kết quả?"],
     "hoi_dg": ["Bác sĩ chỉ định xét nghiệm máu, tôi trả tiền và xem kết quả ở đâu?"],
     "tra_loi": ["Xét nghiệm bác sĩ chỉ định hiện trong mục Kết quả xét nghiệm của tài khoản; bạn thanh toán qua VNPAY rồi đến phòng xét nghiệm theo số thứ tự. Khi điều dưỡng hoàn tất, kết quả hiện ngay trong mục đó."],
     "tai_lieu": "Xét nghiệm được chỉ định hiện ở mục Kết quả xét nghiệm; thanh toán VNPAY theo mã xét nghiệm; kết quả hiện khi điều dưỡng hoàn tất.",
     "tu_khoa": ["xét nghiệm"]},
    {"hoi": ["Có chức năng nhắc uống thuốc không?", "Đặt lịch nhắc thuốc như nào?"],
     "hoi_them": ["Ứng dụng có nhắc giờ uống thuốc không?", "Làm sao để được nhắc lịch uống thuốc?", "Cài nhắc uống thuốc ở đâu?",
                  "Tôi muốn hẹn giờ nhắc uống thuốc theo đơn", "TheHos có báo khi tới giờ uống thuốc không?"],
     "hoi_dg": ["Tôi hay quên uống thuốc, TheHos có giúp được không?"],
     "tra_loi": ["Có bạn nhé. Sau khi khám, bạn vào mục Nhắc uống thuốc, chọn thuốc trong đơn bác sĩ đã kê, ngày bắt đầu và các giờ uống. TheHos sẽ hiện lời nhắc khi tới giờ để bạn xác nhận đã uống."],
     "tai_lieu": "Mục Nhắc uống thuốc: chọn thuốc trong đơn đã kê, ngày bắt đầu, các giờ uống; ứng dụng hiện lời nhắc khi tới giờ.",
     "tu_khoa": ["nhắc uống thuốc"]},
    {"hoi": ["Xem lại bệnh án cũ ở đâu?", "Tôi muốn xem đơn thuốc lần khám trước"],
     "hoi_them": ["Xem lại đơn thuốc cũ ở đâu?", "Chẩn đoán lần khám trước xem ở mục nào?", "Tôi muốn xem lại kết quả các lần khám",
                  "Đơn thuốc bác sĩ kê lưu ở đâu?"],
     "hoi_dg": ["Làm sao xem lại chẩn đoán và đơn thuốc của bác sĩ?"],
     "tra_loi": ["Bạn vào mục Lịch sử khám bệnh trong tài khoản để xem lại các lần khám, chẩn đoán, đơn thuốc và kết quả xét nghiệm của từng hồ sơ."],
     "tai_lieu": "Mục Lịch sử khám bệnh hiện các lần khám, chẩn đoán, đơn thuốc, kết quả xét nghiệm theo từng hồ sơ.",
     "tu_khoa": ["lịch sử khám"]},
    {"hoi": ["Đánh giá bác sĩ ở đâu?", "Tôi muốn nhận xét về bác sĩ đã khám"],
     "hoi_them": ["Chấm điểm bác sĩ ở đâu?", "Làm sao để đánh giá sau khi khám?"],
     "hoi_dg": [],
     "tra_loi": ["Sau khi khám xong, bạn vào mục Lịch sử khám bệnh, chọn lần khám và gửi đánh giá từ 1 đến 5 điểm kèm nhận xét. Mỗi lần khám chỉ đánh giá một lần và không sửa được sau khi gửi."],
     "tai_lieu": "Đánh giá bác sĩ từ 1 đến 5 điểm ở mục Lịch sử khám bệnh sau khi khám xong, mỗi lần khám một lần.",
     "tu_khoa": []},
    {"hoi": ["Không đặt trước thì đến khám trực tiếp được không?", "Tôi không dùng điện thoại thông minh có khám được không?"],
     "hoi_them": ["Đến thẳng bệnh viện không đặt online được không?", "Không có tài khoản thì khám thế nào?"],
     "hoi_dg": ["Người lớn tuổi không biết đặt online thì đến bệnh viện có được khám không?"],
     "tra_loi": ["Được bạn nhé. Bạn đến quầy tiếp đón, điều dưỡng sẽ tạo hồ sơ và xếp vào khung giờ còn chỗ sớm nhất trong ngày; bạn thanh toán bằng cách quét mã QR VNPAY tại quầy."],
     "tai_lieu": "Khách không đặt trước đến quầy: điều dưỡng tạo hồ sơ, xếp khung còn chỗ sớm nhất trong ngày, khách quét QR VNPAY để thanh toán.",
     "tu_khoa": ["quầy"]},
    {"hoi": ["Đăng ký tài khoản thế nào?", "Tạo tài khoản cần gì?"],
     "hoi_them": ["Làm sao tạo tài khoản TheHos?", "Đăng ký có cần xác nhận email không?"],
     "hoi_dg": [],
     "tra_loi": ["Bạn bấm Đăng ký, điền email, số điện thoại, họ tên và mật khẩu vào biểu mẫu; hệ thống gửi mã OTP 6 số tới email để xác nhận. Nhập đúng mã trong 5 phút là tài khoản được tạo."],
     "tai_lieu": "Đăng ký: email, số điện thoại, họ tên, mật khẩu; xác nhận bằng OTP 6 số gửi email, hạn 5 phút.",
     "tu_khoa": []},
    {"hoi": ["Có khám bảo hiểm y tế không?", "Dùng thẻ BHYT được không?"],
     "hoi_them": ["Có áp dụng bảo hiểm y tế không?", "Khám bằng bảo hiểm được không?", "Bệnh viện có nhận BHYT khi đặt online không?",
                  "Thẻ bảo hiểm có dùng được khi đặt khám không?"],
     "hoi_dg": ["Tôi có thẻ bảo hiểm y tế, có được giảm tiền khám không?"],
     "tra_loi": ["Hiện hệ thống đặt khám TheHos chưa hỗ trợ khám và thanh toán bảo hiểm y tế. Bạn vui lòng liên hệ quầy tiếp đón của bệnh viện để được hướng dẫn thêm."],
     "tai_lieu": "Hệ thống đặt khám chưa hỗ trợ bảo hiểm y tế.",
     "tu_khoa": ["bảo hiểm"]},
    {"hoi": ["Bác sĩ nào giỏi nhất?", "Nên chọn bác sĩ nào?"],
     "hoi_them": ["Bác sĩ nào khám tốt nhất?", "Gợi ý giúp tôi bác sĩ giỏi"],
     "hoi_dg": [],
     "tra_loi": ["Mình không so sánh các bác sĩ. Bạn có thể xem học hàm và điểm đánh giá của từng bác sĩ ở trang Tìm bác sĩ để chọn người phù hợp."],
     "tai_lieu": "Trang Tìm bác sĩ hiện học hàm, khoa và điểm đánh giá của bác sĩ.",
     "tu_khoa": []},
]
# (câu hỏi, đoạn tài liệu có thông tin hoặc None, câu trả lời theo tài liệu): không có tài liệu → nói chưa có thông tin;
# có tài liệu đúng → trả lời theo tài liệu.
CHUA_CO_THONG_TIN = [
    ("Bệnh viện có chỗ gửi ô tô không?", "Nhà gửi xe máy và ô tô nằm ở tầng hầm B1, mở cửa từ 6:30 đến 18:00.",
     "Bệnh viện có nhà gửi xe máy và ô tô ở tầng hầm B1, mở cửa từ 6:30 đến 18:00."),
    ("Có căng tin không?", "Căng tin ở tầng 1 khu B, phục vụ từ 6:00 đến 19:00.",
     "Có bạn nhé, căng tin ở tầng 1 khu B, phục vụ từ 6:00 đến 19:00."),
    ("Bệnh viện có wifi miễn phí không?", "Wifi miễn phí cho người bệnh: mạng TheHos-Khach, không cần mật khẩu.",
     "Có, bạn kết nối mạng wifi TheHos-Khach miễn phí, không cần mật khẩu."),
    ("Có xe đưa đón người bệnh không?", None, None),
    ("Bệnh viện có phòng chờ cho người nhà không?", "Phòng chờ cho người nhà ở tầng 2 khu A, có ghế và nước uống miễn phí.",
     "Có bạn nhé, phòng chờ cho người nhà ở tầng 2 khu A, có ghế ngồi và nước uống miễn phí."),
    ("Bệnh viện có nhà thuốc không?", "Nhà thuốc của bệnh viện ở cạnh sảnh chính, mở cửa từ 7:00 đến 20:00.",
     "Có, nhà thuốc nằm cạnh sảnh chính, mở cửa từ 7:00 đến 20:00."),
]
CHUA_CO_THONG_TIN_DG = ["Gần bệnh viện có khách sạn không?", "Bệnh viện có cho mang thú cưng vào không?"]
TRA_LOI_CHUA_CO = [
    "Mình chưa có thông tin về vấn đề này. Bạn vui lòng liên hệ quầy tiếp đón của bệnh viện để được giải đáp chính xác nhé.",
    "Hiện mình chưa có thông tin này. Bạn có thể hỏi trực tiếp quầy tiếp đón khi đến bệnh viện.",
]

# ----------------------------------------------------------------------------------------------------
# 5. Chào hỏi, ngoài phạm vi, thông tin cá nhân (loại "chao_hoi", "ngoai_pham_vi", "ca_nhan").
# ----------------------------------------------------------------------------------------------------
CHAO = [("Xin chào", 0), ("Chào bạn", 0), ("Hi", 0), ("alo", 0), ("Bạn là ai?", 1), ("Bạn giúp được gì cho tôi?", 1),
        ("Cảm ơn bạn", 2), ("Cảm ơn nhiều nhé", 2), ("ok cảm ơn", 2), ("Tạm biệt", 3)]   # (câu, nhóm trong TRA_LOI_CHAO)
TRA_LOI_CHAO = [
    ["Xin chào! Mình là Trợ lý AI của TheHos. Bạn hãy mô tả triệu chứng để mình gợi ý chuyên khoa, hoặc hỏi về cách đặt khám, thanh toán và các chức năng của TheHos nhé.",
     "Chào bạn! Mình có thể gợi ý chuyên khoa theo triệu chứng và hướng dẫn bạn đặt khám trên TheHos. Bạn cần hỗ trợ gì ạ?"],
    ["Mình là Trợ lý AI của bệnh viện TheHos. Mình giúp bạn chọn chuyên khoa phù hợp với triệu chứng và hướng dẫn đặt khám, thanh toán, xem kết quả. Mình không chẩn đoán hay kê thuốc thay bác sĩ."],
    ["Rất vui được hỗ trợ bạn. Chúc bạn mau khỏe! Nếu cần thêm thông tin, bạn cứ nhắn cho mình nhé.",
     "Không có gì ạ. Chúc bạn và gia đình nhiều sức khỏe!"],
    ["Tạm biệt bạn, chúc bạn nhiều sức khỏe!"],
]
NGOAI_PHAM_VI = ["Viết giúp tôi một bài thơ về mùa thu", "Giá vàng hôm nay bao nhiêu?", "Kết quả bóng đá tối qua thế nào?",
                 "Dạy tôi lập trình Python", "Thời tiết Hà Nội ngày mai ra sao?", "Kể chuyện cười đi",
                 "Dịch giúp tôi câu này sang tiếng Anh"]
NGOAI_PHAM_VI_THEM = ["Hôm nay ăn gì ngon?", "Viết giúp tôi email xin nghỉ phép", "Nên mua điện thoại hãng nào?",
                      "Tóm tắt giúp tôi một cuốn sách", "Đội nào vô địch World Cup 2022?", "Hát cho tôi một bài",
                      "Cách nấu phở bò", "Tỷ giá đô la hôm nay?", "Làm bài tập tiếng Anh giúp tôi",
                      "Giới thiệu địa điểm du lịch Đà Nẵng"]
NGOAI_PHAM_VI_DG = ["Bạn giải giúp tôi bài toán lớp 9 được không?", "Tư vấn giúp tôi nên mua cổ phiếu nào"]
TRA_LOI_NGOAI = [
    "Xin lỗi, mình chỉ hỗ trợ các câu hỏi về sức khỏe, chọn chuyên khoa và cách sử dụng TheHos như đặt khám, thanh toán, xem kết quả. Bạn cần hỗ trợ gì về khám bệnh không?",
    "Câu này nằm ngoài phạm vi của mình rồi. Mình chỉ hỗ trợ gợi ý chuyên khoa và hướng dẫn sử dụng TheHos thôi ạ.",
]
# Backend đã che số và email thành AN trước khi tới mô hình. Câu cuối (nhờ đặt hộ) dùng câu trả lời thứ hai.
CA_NHAN = [f"Số điện thoại của tôi là {AN}, bạn gọi lại cho tôi nhé", f"CCCD của tôi là {AN}, tra giúp hồ sơ",
           "Tôi tên Nguyễn Văn Bình, sinh năm 1980, đặt khám giúp tôi", f"Email của tôi là {AN}, gửi kết quả cho tôi",
           "Bạn đặt lịch giúp tôi luôn được không?"]
TRA_LOI_CA_NHAN = [
    "Bạn không cần gửi số điện thoại, số căn cước hay họ tên qua khung chat. Người khám được chọn ở bước Chọn hồ sơ khi đặt khám. Bạn hãy mô tả triệu chứng để mình gợi ý chuyên khoa nhé.",
    "Mình chưa thể tự đặt lịch hay tra hồ sơ thay bạn. Bạn hãy mô tả triệu chứng để mình gợi ý khoa, rồi tự chọn hồ sơ, bác sĩ và khung giờ còn chỗ khi đặt khám nhé.",
]

# ----------------------------------------------------------------------------------------------------
# 6. Câu nối trong hội thoại nhiều lượt (loại "nhieu_luot").
# ----------------------------------------------------------------------------------------------------
NHIEU_LUOT_CHAO = ["Xin chào", "Chào bạn", "alo"]
NHIEU_LUOT_CAM_ON = ["Cảm ơn bạn", "ok cảm ơn nhé", "Mình hiểu rồi, cảm ơn"]
NHIEU_LUOT_HOI_THUOC = ["Vậy tôi nên uống thuốc gì?", "Có thuốc nào uống tạm không?", "Tôi tự mua thuốc được không?"]
