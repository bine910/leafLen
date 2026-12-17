**HỌC VIỆN CÔNG NGHỆ BƯU CHÍNH VIỄN THÔNG**

KHOA CÔNG NGHỆ THÔNG TIN

**LeafLens**

Ứng dụng nhận dạng & chăm sóc cây trồng

*Đề tài 30 — Môn Phát triển ứng dụng di động*

**BÁO CÁO PHÂN TÍCH DỰ ÁN**

**Phiên bản 4 — Dữ liệu seed, mô hình bệnh & phạm vi chẩn đoán**

*Nhóm 2 thành viên • Android (Kotlin + Jetpack Compose) • Cập nhật: 28/10/2026*

---

## 0. Thay đổi so với phiên bản 3

Phiên bản 3 chốt kiến trúc AI lai và giữ nguyên đến nay. Rà soát tầng dữ liệu và chọn mô hình thực tế phát hiện bốn điểm cần bổ sung.

**① Danh mục cây rỗng lúc cài mới.** v3 đặt `plants` là cache tăng dần theo quá trình sử dụng, trong khi F5.1 là "Browse catalog" và F5.2 là "Tìm kiếm cây theo tên". Mở app lần đầu, hai tính năng này không có dữ liệu để hiển thị — persona B phải tự scan trước mới tra cứu được, mâu thuẫn với chính mục đích của tính năng tra cứu.

**② Tập loài của mô hình bệnh không giao với tập cây preload.** v3 định `plant_care` là "~30 cây phổ biến" (cây cảnh), còn `diseases` theo 38 lớp PlantVillage (14 loài nông nghiệp). Hai tập rời nhau, nên luồng "scan lá cà chua bệnh → xem chi tiết cây" đứt ở bước cuối.

**③ Không có bước đối chiếu tên khoa học.** v3 nói khoá đối chiếu là tên khoa học và định danh GBIF do Pl@ntNet trả về, nhưng `plant_care` do nhóm tự soạn bằng tên tự tra. Hai bên có thể lệch do synonym (*Sansevieria trifasciata* / *Dracaena trifasciata*), dẫn tới match hụt trên chính những cây đã có đủ dữ liệu.

**④ Chốt mô hình bệnh — và nó giải quyết được vấn đề cây cảnh.** v3 giả định dùng mô hình PlantVillage thuần, 38 lớp, 14 loài nông nghiệp, không có cây cảnh trong nhà nào. Mô hình đã chọn (mục 2.2) có **54 lớp trên 19 loài**, trong đó 16 lớp thuộc 5 loài cây trong nhà: nha đam, xương rồng tai thỏ, trầu bà, lưỡi hổ, cỏ lan chi. Persona A lần đầu được phục vụ trực tiếp, không phải chỉ gián tiếp qua rau trồng chậu.

Ngoài ra, phân tích luồng chẩn đoán làm lộ hai ràng buộc chưa được ghi nhận: mô hình là classifier **closed-set** (mục 2.3), và 5 trong 19 loài chỉ có nhãn theo **một chiều** (mục 2.4). Cả hai đều buộc phải xử lý ở tầng hiển thị.

**Cập nhật 28/10:** dữ liệu seed đã dựng xong. Chạy `build_seed.py` làm lộ thêm ba quyết định về schema và đối chiếu loài (mục 3.5, 6, 6.1), cộng một đề xuất cho lịch nhắc tưới (mục 6.3).

Các mục bị ảnh hưởng: 1, 2, 5, 6, 7, 8, 10. Kiến trúc lai, tech stack, personas và timeline tổng thể giữ nguyên.

---

## 1. Tổng quan dự án

LeafLens là ứng dụng Android giúp người dùng nhận dạng cây trồng, chẩn đoán bệnh trên lá, và quản lý việc chăm sóc cây hàng ngày. Ứng dụng không có server riêng: dữ liệu người dùng lưu cục bộ bằng Room, nhận dạng loài gọi dịch vụ Pl@ntNet, chẩn đoán bệnh chạy hoàn toàn trên thiết bị.

| **Thông tin** | **Chi tiết** |
| --- | --- |
| Tên dự án | LeafLens — Nhận dạng & Chăm sóc cây trồng |
| Đề tài | Đề 30 — Nhận dạng cây qua ảnh |
| Môn học | Phát triển ứng dụng di động (Mobile App Development) |
| Trường | Học viện Công nghệ Bưu chính Viễn thông (PTIT) |
| Số thành viên | 2 người |
| Nền tảng | Android (Kotlin + Jetpack Compose) |
| Backend | Không có server riêng. Pl@ntNet API (nhận dạng loài) + TFLite on-device (chẩn đoán bệnh) + Room DB (dữ liệu người dùng) |
| Mô hình bệnh | `KumarjitC/plantulus-doctor` — EfficientNetV2-B0, 54 lớp / 19 loài, có cả cây trong nhà |
| Dữ liệu nội dung | Seed 65 cây nạp sẵn khi cài + cache tăng dần theo lần scan |
| Yêu cầu mạng | Chỉ cần mạng khi nhận dạng loài. Danh mục, chẩn đoán bệnh, vườn của tôi, nhật ký, nhắc nhở hoạt động offline. **Ảnh minh hoạ cây cần mạng lần đầu** (xem 6.2) — phần chữ hiển thị đầy đủ offline |
| Repository | github.com/bine910/leafLen |

---

## 2. Kiến trúc AI

### 2.1. Pl@ntNet API — nhận dạng loài

- Gói Free: 500 lượt nhận dạng mỗi ngày, đăng ký tại my.plantnet.org.
- Nhận dạng hơn 50.000 loài, bao phủ cả cây cảnh trong nhà lẫn cây dại ngoài tự nhiên.
- Mỗi request gửi tối đa 5 ảnh JPG/PNG của cùng một cá thể; trả về danh sách loài xếp theo điểm tin cậy giảm dần (0–1), kèm `scientificNameWithoutAuthor`, `genus`, `family`, `commonNames[]` và định danh `gbif.id` / `powo.id`.
- Các route phân loại (`/v2/species`, `/v2/projects/{project}/species`, `/v2/projects/{project}/species/align`) phục vụ việc dựng dữ liệu seed, không dùng lúc runtime.

### 2.2. Mô hình TFLite — chẩn đoán bệnh

**Mô hình đã chốt:** `KumarjitC/plantulus-doctor` trên Hugging Face. EfficientNetV2-B0 (ImageNet pre-trained) fine-tune cho 54 lớp trên 19 loài.

Lý do chọn, theo đúng thứ tự tiêu chí:

| Tiêu chí | Đáp ứng |
| --- | --- |
| Ship sẵn `.tflite` | `plantulus_doctor_fp16.tflite`, float16, ~12 MB |
| Nhãn cùng nguồn | `classes.json` (thứ tự output) + `class_info.json` (label, plant, disease, is_healthy, display_name) |
| Tài liệu preprocessing | `preprocessing.json` — đặc tả đầy đủ, hiếm có ở các repo khác |
| Phủ cây trong nhà | 5 loài, 16 lớp — các repo PlantVillage thuần không có |

Đặt file trong `app/src/main/assets/`. Bắt buộc cấu hình `androidResources { noCompress += "tflite" }` trong `build.gradle.kts`, nếu không Gradle sẽ nén và TFLite không map được bộ nhớ.

**Preprocessing — đặc tả chính xác, hai cái bẫy**

```
input       : RGB, float32, giá trị trong [0, 255]
input_shape : [1, 224, 224, 3]
resize      : cạnh ngắn → 256px, centre-crop 256×256, centre-crop 224×224
output      : softmax 54 lớp, thứ tự theo classes.json
```

> **Bẫy 1 — KHÔNG chia 255.** Mô hình tự normalize bên trong. Pipeline TFLite mặc định trên Android gần như luôn có `NormalizeOp(0f, 255f)`; viết theo mẫu phổ biến là sai ngay. Output vẫn ra softmax đẹp nhưng hoàn toàn rác — không crash, không báo lỗi, chỉ sai âm thầm.

> **Bẫy 2 — scale theo cạnh ngắn, không phải resize vuông.** `ResizeOp(256, 256, BILINEAR)` ép méo tỷ lệ, khác hẳn đặc tả. Đúng ra: `scale = 256f / min(width, height)` → resize theo scale đó → `ResizeWithCropOrPadOp(224, 224)`.

**Ràng buộc về nhãn.** File `.tflite` chỉ trả về vector xác suất, không trả về chữ. Ánh xạ index → tên lớp nằm ở `classes.json`, thứ tự đóng băng từ lúc train.

> **Quy tắc bắt buộc:** `.tflite` và file nhãn phải tải từ **cùng một repo, cùng một lần**. Ghép chéo hai nguồn làm mọi chẩn đoán lệch nhãn mà vẫn trông hợp lý — loại lỗi khó phát hiện nhất trong dự án này.
>
> **Lưu ý riêng:** `class_info.json` là file mô tả, có thể sắp khác `classes.json`. **Thứ tự output lấy từ `classes.json`**, không lấy từ `class_info.json`. Phụ lục A dùng thứ tự của `class_info.json` và phải được đối chiếu lại trước khi dùng làm khoá index.

**Ba bước kiểm chứng trước khi dùng bảng `diseases`:**

1. Đọc `Interpreter.getOutputTensor(0).shape()`, xác nhận đúng `[1, 54]`.
2. Đếm số phần tử `classes.json`, phải bằng 54, và so khớp từng dòng với `class_info.json`.
3. Chạy một ảnh đã biết trước kết quả (ví dụ lá trầu bà), kiểm tra index trả về có trỏ đúng nhãn không. Bước này đồng thời kiểm chứng cả hai bẫy preprocessing ở trên.

### 2.3. Phạm vi chẩn đoán — vấn đề closed-set

Mô hình phủ 19 loài. Mọi loài ngoài danh sách đó đều **không có lớp để rơi vào**, và vì đây là classifier closed-set — không tồn tại lớp "không nhận ra" — nó vẫn buộc phải chọn một trong 54 lớp và vẫn trả về điểm tin cậy cao. Model card của repo nói thẳng điều này: mô hình luôn trả về một trong 54 lớp kể cả với ảnh không liên quan.

Đưa ảnh lá vạn niên thanh vào, kết quả có thể là `tomato_late_blight 0.62`. Vô nghĩa nhưng hiển thị y hệt kết quả thật.

**Giải pháp đã chốt — F1.8:** dùng kết quả nhận dạng loài của Pl@ntNet để kiểm soát (gate) việc hiển thị card bệnh.

Hệ quả trực tiếp: **nhánh chẩn đoán bệnh tuy chạy xong trước nhưng phải chờ nhánh nhận dạng loài mới được render.** Điều này thay thế mô tả ở v3 mục 6.1 ("kết quả bệnh hiện trước vì chạy cục bộ, nhanh hơn") — hiện trước rồi rút lại sau 2 giây tệ hơn là chờ.

### 2.4. Độ phủ không đồng đều — trường `coverage`

Trong 19 loài, không phải loài nào cũng có đủ cả lớp khoẻ lẫn lớp bệnh. Năm loài chỉ có nhãn **một chiều**, nghĩa là với loài đó mô hình luôn trả về cùng một kết quả bất kể ảnh đầu vào — output là hằng số, không mang thông tin.

| Loài | Lớp có trong mô hình | Mô hình luôn nói |
| --- | --- | --- |
| Blueberry | `blueberry_healthy` | "Khoẻ mạnh" — kể cả lá bệnh nặng |
| Raspberry | `raspberry_healthy` | "Khoẻ mạnh" |
| Soybean | `soybean_healthy` | "Khoẻ mạnh" |
| Orange | `orange_haunglongbing_citrus_greening` | "Vàng lá gân xanh" — kể cả lá khoẻ |
| Squash | `squash_powdery_mildew` | "Phấn trắng" — kể cả lá khoẻ |

Đây là lỗi **cấu trúc không gian nhãn**, không phải lỗi độ tin cậy: mô hình không lưỡng lự, nó rất tự tin vào đúng lớp duy nhất nó có. Không ngưỡng tin cậy nào lọc được.

Rủi ro cụ thể: ba loài đầu báo khoẻ nhầm, người dùng không xử lý và cây chết. Hai loài sau báo bệnh nhầm — riêng vàng lá gân xanh (greening) là bệnh không chữa được, cách xử lý tiêu chuẩn là chặt bỏ cả cây.

**Quyết định:** giữ cả 5 loài trong whitelist, nhưng **không bao giờ hiển thị kết luận**. Thay vào đó hiển thị câu phạm vi, qua trường `coverage` gán ở cấp loài:

| `coverage` | Loài | Hiển thị ở card bệnh |
| --- | --- | --- |
| `full` | 14 loài còn lại | Kết luận bình thường (khoẻ / tên bệnh + độ chắc chắn) |
| `healthy_only` | Blueberry, Raspberry, Soybean | "Mô hình chưa học bệnh nào trên [loài] — chưa kết luận được tình trạng sức khoẻ." |
| `disease_only` | Orange, Squash | "Mô hình chỉ học duy nhất bệnh [X] trên [loài], không có lớp đối chứng khoẻ mạnh — chưa xác nhận được cây có bệnh này hay không." |

> **Ràng buộc tuyệt đối:** với `healthy_only` không được xuất hiện chữ "khoẻ mạnh"; với `disease_only` không được xuất hiện tên bệnh như một kết luận. Cả hai trường hợp chỉ mô tả giới hạn của mô hình.

Lợi ích của việc giữ thay vì loại: người dùng hiểu được **ranh giới** của công cụ thay vì chỉ thấy "không hỗ trợ". Đây là giá trị về minh bạch, không phải giá trị chẩn đoán — phạm vi chẩn đoán thực tế vẫn là **14 loài**.

### 2.5. Luồng xử lý một lần scan (thay thế mục 2.3 của v3)

**Bước 1 — Tiền xử lý.** CameraX chụp → xoay theo EXIF → scale cạnh ngắn về 256 → centre-crop 224×224 → giữ float32 trong [0, 255], **không chia 255**.

**Bước 2 — Chạy song song.**
- Nhánh A → Pl@ntNet API, khoảng 1–3 giây.
- Nhánh B → TFLite on-device, khoảng 100–300 ms trên máy thật.

**Bước 3 — Nhánh B xong trước, giữ kết quả trong ViewModel, chưa render.**

**Bước 4 — Nhánh A trả về, rẽ nhánh theo loài:**

| Loài Pl@ntNet trả về | Xử lý card bệnh |
| --- | --- |
| Thuộc 19 loài, `coverage = full` | Render kết quả nhánh B (sang bước 5) |
| Thuộc 19 loài, `coverage` một chiều | Hiển thị câu phạm vi theo mục 2.4, **không** render kết luận |
| Ngoài 19 loài | "Chưa hỗ trợ chẩn đoán bệnh cho loài này" — trạng thái **đúng**, không phải lỗi |
| API thất bại / mất mạng | Render nhánh B kèm cảnh báo "chưa xác minh được loài" + nút để người dùng tự xác nhận |

**Bước 5 — Với `coverage = full`, rẽ tiếp theo nhãn và độ chắc chắn:**

| Điều kiện | Hiển thị |
| --- | --- |
| Nhãn kết thúc `_healthy` | Card xanh "Cây khoẻ mạnh", không có banner cảnh báo |
| Nhãn bệnh, `top1 ≥ 0.50` **và** `top1 − top2 ≥ 0.20` | Tên bệnh + nút "Xem cách xử lý" |
| Không đạt hai điều kiện trên | "Có dấu hiệu bất thường nhưng chưa xác định rõ" + gợi ý chụp lại gần hơn |

> Dùng **hai tiêu chí** chứ không phải một ngưỡng đơn. Một ngưỡng đơn để lọt trường hợp `0.62 / 0.58` (mô hình đang lưỡng lự giữa hai bệnh) và chặn nhầm trường hợp `0.55 / 0.08` (mô hình dứt khoát). Margin top1−top2 bắt đúng cái mà ngưỡng đơn bỏ sót.

**Bước 6 — Tra bảng `diseases`** bằng chuỗi nhãn gốc làm khoá.

**Bước 7 — Ghi `scan_history`** cả hai kết quả, kể cả khi một nhánh thất bại.

**Đối chiếu chéo (F1.9).** Chuỗi nhãn đã chứa sẵn tên cây (`tomato_`). So với loài Pl@ntNet trả về: trùng thì tăng độ tin cậy; lệch thì vẫn hiển thị nhưng hạ giọng thành "Triệu chứng giống bệnh X trên cà chua". Chỉ là một phép so chuỗi.

**Hiển thị độ chắc chắn.** Với card bệnh, dùng nhãn **cao / trung bình / thấp** thay vì phần trăm thô. Lý do ở mục 2.7 — con số phần trăm của mô hình này là lời hứa nó không giữ được trên ảnh thực tế. Phần trăm giữ cho card loài (Pl@ntNet), ở đó con số có nghĩa thật.

### 2.6. Đối chiếu loài với dữ liệu nội bộ

Pl@ntNet trả về tên khoa học theo hệ thống phân loại của riêng nó; `plant_care` và whitelist do nhóm tự soạn. Hai bên phải khớp mới tra được dữ liệu.

**Khoá chính: `gbif_id`** — mã số 1–9 chữ số định danh taxon trong GBIF, không dấu, không bị ảnh hưởng bởi chuỗi tác giả hay ký tự hybrid `×`.

**Khoá match cho 5 loài cây trong nhà** (tên khoa học lấy trực tiếp từ data card của dataset gốc):

| Nhãn mô hình | Tên khoa học | Tên Việt | Cấp match |
| --- | --- | --- | --- |
| `aloe_*` | *Aloe vera* | Nha đam / lô hội | Loài |
| `cactus_*` | *Opuntia* sp. | Xương rồng tai thỏ | **Chi** |
| `money_plant_*` | *Epipremnum aureum* | Trầu bà | Loài |
| `snake_plant_*` | *Dracaena trifasciata* (cũ: *Sansevieria trifasciata*) | Lưỡi hổ | **Loài** |
| `spider_plant_*` | *Chlorophytum comosum* | Cỏ lan chi | Loài |

> **Xương rồng match ở cấp chi *Opuntia*, không phải cấp họ Cactaceae.** Dataset chỉ gồm Opuntia (xương rồng tai thỏ / lê gai). Nếu gate ở cấp họ, app sẽ chẩn đoán bừa cho mọi loại xương rồng cầu, *Echinopsis*, *Astrophytum*… mà mô hình chưa từng thấy.

> **Lưỡi hổ phải gate ở cấp LOÀI, không được rơi xuống cấp chi.** Chi *Dracaena* trong danh sách seed còn có phát tài (*D. fragrans*) và phát lộc (*D. sanderiana*) — hai cây mô hình chưa từng thấy. Gate ở cấp chi sẽ chẩn bệnh cho phát tài bằng dữ liệu lưỡi hổ. Đây là quy tắc **trái ngược** với Opuntia ở trên; dễ viết nhầm thành một.

> **Lưỡi hổ bắt buộc có cả hai tên trong `plant_aliases`.** Chi *Sansevieria* được gộp vào *Dracaena* năm 2017; tuỳ phiên bản referential mà Pl@ntNet trả tên nào.

**Cascade match lúc runtime:**

```
1. gbif_id HOẶC gbif_matched_id khớp  → dữ liệu chăm sóc đầy đủ của loài
2. scientific_name đã normalize       → dữ liệu chăm sóc đầy đủ của loài
3. bảng plant_aliases (synonym)       → dữ liệu chăm sóc đầy đủ của loài
4. genus khớp                         → hướng dẫn chung theo chi (và gate Opuntia)
5. family khớp                        → hướng dẫn chung theo họ (F2.4)
6. không khớp gì                      → chỉ hiển thị tên + ảnh từ API
```

> **Bậc 1 phải so cả hai cột.** Với ba cây có tên nhập là synonym (mục 3.5), seed lưu `gbif_id` của tên chuẩn và `gbif_matched_id` của tên cũ. Pl@ntNet dùng hệ phân loại POWO, không phải GBIF, nên có thể trả về mã của một trong hai. So một cột là trượt.

> **Yêu cầu giao diện:** phải hiển thị rõ app đang ở bậc nào. "Hướng dẫn chăm sóc cho *Ficus lyrata*" khác hẳn "Hướng dẫn chung cho chi *Ficus*". Thầy đánh giá cao tính hướng người dùng — ứng dụng thành thật về độ chắc chắn của nó đáng tin hơn ứng dụng nói chung chung.

### 2.7. Giới hạn đã biết của mô hình

**Nửa nông nghiệp (38 lớp PlantVillage) yếu trên ảnh thực tế.** Ảnh PlantVillage là lá đã ngắt khỏi cây, đặt trên nền xám hoặc đen đơn sắc, chụp trong điều kiện phòng thí nghiệm. Các nghiên cứu đo lại đều ghi nhận sụt giảm lớn: Mohanty và cộng sự đạt 99,35% trên chính tập này nhưng rơi xuống khoảng 31% trên dataset khác; Ferentinos ghi nhận tụt từ 99,5% xuống khoảng 33% khi test trên ảnh điều kiện canh tác. Nguyên nhân: mô hình học theo đường dễ nhất, ghi nhớ bối cảnh nền thay vì đặc trưng bệnh lý trên lá.

**Nửa cây trong nhà (16 lớp) có thể khoẻ hơn.** Nguồn của phần này là ảnh người dùng chụp từ Roboflow Universe, giữ nguyên kích thước và giá trị pixel gốc, không phải ảnh lá rời dựng trong phòng lab. Chưa đo được nên chưa khẳng định, nhưng nếu đúng thì **phần phục vụ persona A lại là phần đáng tin hơn** — đáng ghi nhận trong báo cáo như một quan sát kiến trúc.

**Chốt chặn rẻ nhất: hướng dẫn chụp.** Overlay camera yêu cầu người dùng ngắt một lá, đặt lên nền trơn (bàn tay, tờ giấy trắng, sàn). Việc này kéo ảnh đầu vào về gần phân bố train, và là cách duy nhất trong tầm dự án để nâng độ chính xác thực tế.

**Bias trong test set Aloe.** Dataset tự cảnh báo: ảnh augmented của Aloe lọt vào `test`/`valid` trước khi split, nên chỉ số cho 5 lớp Aloe là lạc quan hơn thực tế. Không trích accuracy tổng thể trong báo cáo mà không kèm lưu ý này.

**Định vị trung thực trong báo cáo:**
- Nhận dạng loài → phục vụ **mọi cây** (Pl@ntNet, hơn 50.000 loài)
- Chẩn đoán bệnh → **14 loài** có độ phủ đủ, gồm 5 cây trong nhà và nhóm rau quả trồng chậu, và cần chụp đúng cách

---

## 3. Dữ liệu

### 3.1. Thành phần danh sách seed

| Nhóm | Số lượng | Lý do |
| --- | --- | --- |
| 19 loài của mô hình bệnh | 19 | **Bắt buộc** — thiếu thì luồng chẩn đoán đứt ở màn Chi tiết cây |
| Cây cảnh trong nhà phổ biến VN | 25 | Trầu bà, vạn niên thanh, lan ý, cau tiểu trâm, kim tiền… |
| Cây ban công / sân vườn | 12 | Hoa giấy, sứ, nguyệt quế, hồng, lan… |
| Rau trồng chậu (ngoài 19 loài trên) | 9 | Húng quế, bạc hà, rau muống, tía tô… |
| **Tổng** | **65** | Danh sách cụ thể: `leaflens_seed_plants.csv` |

**Bốn tiêu chí lọc từng cây:**

1. Có bài Wikipedia (tiếng Việt hoặc Anh) — nếu không thì bước mô tả tự động hụt
2. Pl@ntNet nhận ra được — kiểm bằng `/v2/species?prefix=...`
3. Nhận dạng được qua **lá hoặc hoa**, không phải chỉ qua dáng cây
4. Ưu tiên cây **có độc tính đáng nói** — trầu bà, vạn niên thanh, kim tiền đều chứa calcium oxalate. "Cây này có độc với mèo không" là câu người nuôi thú cưng tra nhiều nhất, và là điểm khác biệt rẻ tiền so với app sinh viên khác.

**Năm bẫy đã phát hiện khi dựng danh sách:**

| Bẫy | Chi tiết |
| --- | --- |
| Chi *Dracaena* có 3 mục | Lưỡi hổ, phát tài, phát lộc — chỉ lưỡi hổ có trong mô hình. Xem cảnh báo gate ở 2.6 |
| Quất ≠ cam | Quất là *Citrus japonica*, lớp `orange` là *Citrus sinensis*. Quất tự động ngoài whitelist — kết quả đúng, nhưng đừng tưởng là bug lúc test |
| Ớt chuông vs ớt cay | Lớp `pepper_bell` là *Capsicum annuum*, mà loài này gồm nhiều giống ớt cay. Gate theo loài sẽ cho qua — chưa xác minh được lá các giống có giống nhau đủ hay không. Lần chạy seed xác nhận: ớt chuông và ớt hiểm dùng chung 4 synonym trong GBIF |
| Tên lai có dấu `×` | *Fragaria × ananassa*, *Petunia × hybrida* — script phải normalize trước khi gọi GBIF, nếu không sẽ miss |
| Ngũ gia bì có thể đã đổi chi | *Schefflera arboricola* nhiều khả năng đã chuyển sang *Heptapleurum arboricola* sau đợt tách chi *Schefflera*. GBIF vẫn coi tên cũ là tên chuẩn, nhưng Pl@ntNet (dùng POWO) có thể trả tên mới — khi đó bậc 1–3 của cascade đều trượt. Xem mục 3.5 |

### 3.2. Quy trình dựng seed

Nguyên tắc: bắt đầu từ **phía nhu cầu**, không từ danh sách loài của Pl@ntNet. Referential của Pl@ntNet phủ hơn 50.000 loài world flora, đa số là cây dại châu Âu và châu Mỹ.

| Bước | Việc | Tự động hoá |
| --- | --- | --- |
| 1 | Lập danh sách 65 cây bằng tên tiếng Việt | Không — **đã xong** |
| 2 | Map tên Việt → tên khoa học | Không — **đã xong**, GBIF đã xác minh |
| 3 | `api.gbif.org/v1/species/match?name=` → `gbif_id` + tên chuẩn | `build_seed.py` |
| 4 | `api.gbif.org/v1/species/{key}/synonyms` → `plant_aliases` (chỉ synonym cấp loài) | `build_seed.py` |
| 5 | GBIF key → Wikidata (P846); hụt thì tra theo tên khoa học (P225) → sitelink viwiki/enwiki | `build_seed.py` |
| 6 | Wikipedia REST summary API → mô tả ngắn + ảnh thumbnail | `build_seed.py` |
| 7 | **Dữ liệu chăm sóc** (tưới, ánh sáng, nhiệt độ, đất, độc tính) | **Không — tự viết**, đã xong |

> **Dùng GBIF làm trục, không dùng `/species/align` của Pl@ntNet.** Pl@ntNet đã trả `gbif.id` trong mỗi kết quả nhận dạng, nên hai bên tự khớp qua cùng một backbone phân loại. GBIF còn trả về danh sách synonym, tức sinh luôn bảng `plant_aliases` — thứ mà align không cho.

**Hình thức thực thi:** `build_seed.py` chạy **một lần trên máy phát triển**, đặt ở `tools/seed/` (ngoài `assets/`, không đóng vào APK):

```
python3 build_seed.py leaflens_seed_plants.csv -o ../../app/src/main/assets/ --contact <email>
```

Xuất `plants_seed.json` + `plant_aliases.json` vào `assets/`, và `seed_report.md` cạnh file CSV. Không chạy lúc runtime, không tốn quota Pl@ntNet. Response thành công được cache ở `tools/seed/.cache/` (gitignore); lỗi không được cache.

Bản 1.1 của script tự xử lý bốn tình huống gặp phải khi chạy thật:

| Tình huống | Xử lý |
| --- | --- |
| Tên nhập là synonym | Dùng tên chuẩn + `gbif_id` chuẩn; lưu mã của tên cũ vào `gbif_matched_id`; tên cũ giữ làm alias |
| Wikidata không có mã GBIF hiện hành | Tra lại theo tên khoa học (P225) |
| Wikipedia trả 429 (giới hạn tốc độ) | Thử lại tối đa 5 lần, chờ 2/4/8/16 giây; ghi rõ lý do lỗi vào báo cáo |
| Một alias trỏ tới nhiều cây | Loại khỏi bảng alias và liệt kê trong báo cáo |

### 3.3. Bảng `diseases`

Khoá là **chuỗi nhãn gốc của mô hình**, giữ nguyên không chỉnh sửa. Repo này đã chuẩn hoá nhãn so với PlantVillage gốc: chữ thường, một dấu gạch dưới, bỏ `___` và dấu gạch thừa.

> `label` vẫn giữ lỗi chính tả `haunglongbing` (đúng ra là Huanglongbing) trong khi `display_name` đã sửa. **Dùng `label` làm khoá**, `display_name` chỉ để tham khảo. Sửa chính tả là lệch khoá tra bảng.

**Đã soạn xong:** `diseases.json`, 54 dòng, khớp thứ tự Phụ lục A. Mỗi dòng gồm tên bệnh tiếng Việt, tác nhân, triệu chứng nhận biết, cách xử lý, phòng ngừa, cùng hai trường phục vụ giao diện:

| Trường | Giá trị | Dùng cho |
| --- | --- | --- |
| `agent_type` | `fungal` 24 · `bacterial` 5 · `viral` 2 · `pest` 2 · `abiotic` 4 · `none` 17 | Quyết định app được nói gì: `abiotic` không gợi ý thuốc, `viral` không hứa chữa |
| `severity` | `high` 8 · `medium` 23 · `low` 6 · `none` 17 | Màu card, mức độ gấp |

Phần xử lý chỉ ghi nhóm hoạt chất (gốc đồng, mancozeb, lưu huỳnh, dầu neem), không ghi tên thương mại hay liều lượng.

**Bốn lớp không phải bệnh mà là lỗi chăm sóc** — giá trị cao với một app lấy chăm sóc làm trọng tâm, vì kết quả nối thẳng sang hướng dẫn chăm sóc chứ không cần thuốc:

| Nhãn | Thực chất |
| --- | --- |
| `aloe_sunburn` | Cháy nắng |
| `snake_plant_leaf_withering` | Héo lá, thường do tưới quá nhiều |
| `spider_plant_leaf_tip_necrosis` | Cháy đầu lá, kinh điển do fluoride trong nước máy |
| `money_plant_manganese_toxicity` | Ngộ độc mangan, do đất hoặc phân sai |

Danh sách 54 nhãn: xem Phụ lục A.

### 3.4. Bản quyền và ghi nguồn

Bắt buộc ghi nguồn trong app (màn About) và trong báo cáo.

| Thành phần | Giấy phép | Ghi chú |
| --- | --- | --- |
| Dataset Indoor Plant Disease (tập hợp — Abdul Ahad, Kaggle) | CC BY 4.0 | Cho phép cả dùng thương mại, bắt buộc attribution |
| — nguồn Aloe Vera (Mendeley Data) | CC BY 4.0 | Khan, Reza, Mojumdar et al. |
| — nguồn Cactus / Cochineal (Mendeley Data) | CC BY 4.0 | Hernández, Martínez, Rodríguez et al. |
| — nguồn Money/Snake/Spider Plant (Roboflow Universe) | Public Domain Equivalent | Attribution vẫn bắt buộc |
| PlantVillage | Theo điều khoản gốc | Mohanty et al. 2016 |
| Mô tả cây (Wikipedia) | CC BY-SA | Ghi "Mô tả: Wikipedia (CC BY-SA)" dưới các mô tả có `description_source` là `vi.wikipedia` |
| Mô tả tự viết | — | `description_source = "manual"`, không cần ghi nguồn |
| Ảnh Pl@ntNet | cc-by-sa kèm citation | Citation nằm trong response |

### 3.5. Kết quả dựng seed (26/10)

| Chỉ số | Kết quả |
| --- | --- |
| Match được GBIF | 65/65 |
| Có Wikidata | 64/65 (57 theo mã GBIF, 7 tra lại theo tên) |
| Có mô tả | 65/65 — 61 từ vi.wikipedia, 4 tự viết |
| Có ảnh | 61/65 — 4 cây còn lại dùng placeholder (F2.7) |
| Alias giữ lại | 1198 (loại 10 alias dùng chung) |
| Hai cây gộp chung mã GBIF | Không có |

**Ba tên GBIF tự đổi sang tên chuẩn:**

| Cây | Tên nhập | Tên chuẩn GBIF |
| --- | --- | --- |
| Cam | *Citrus sinensis* | *Citrus aurantium* |
| Đuôi công | *Calathea makoyana* | *Goeppertia makoyana* |
| Dạ yến thảo | *Petunia × hybrida* | *Petunia × atkinsiana* |

> **Không sửa CSV theo các tên này.** `plant_care.json` nối với `plants` qua `input_name` (tên trong CSV). Đổi CSV mà không đổi `plant_care.json` thì đứt liên kết.

GBIF gộp cam ngọt vào cam chua, nên scan cây cam chua cũng sẽ khớp vào mục "Cam". Rủi ro thấp vì loài này là `disease_only` — app không bao giờ kết luận bệnh.

**Mười alias bị loại** đúng là những chỗ đã dự đoán ở 3.1: ớt chuông và ớt hiểm dùng chung 4 synonym (*Capsicum baccatum*, *C. conicum*, *C. conoides*, *C. longum*); cam và quất dùng chung *Citrus kinokuni*.

**Bốn mô tả tự viết** (`description_source = "manual"`):

| Cây | Lý do |
| --- | --- |
| Ngũ gia bì | Không có trên Wikidata dưới cả mã GBIF lẫn tên *Schefflera arboricola* |
| Lưỡi hổ, Đuôi công, Ớt hiểm | Chỉ có bài tiếng Anh — viết lại bằng tiếng Việt cho đồng bộ giao diện |

> **Chạy lại `build_seed.py` sẽ ghi đè 4 mô tả này.** Từ giờ hiếm khi phải chạy lại; nếu có thì điền lại bằng tay.

**Việc cần làm khi scan thử:** đưa ngũ gia bì vào danh sách 10 cây test. Nếu Pl@ntNet trả *Heptapleurum arboricola*, thêm tay một dòng alias tên đó vào `plant_aliases.json`, trỏ về `gbif_id` của ngũ gia bì.

---

## 4. Bảng tính năng — phần bổ sung

Các mã F đã có ở v3 giữ nguyên. Bổ sung:

| **Mã** | **Tính năng** | **Ghi chú kỹ thuật** | **Giai đoạn** |
| --- | --- | --- | --- |
| F1.8 | Kiểm soát phạm vi chẩn đoán bệnh | Gate card bệnh bằng loài từ Pl@ntNet (mục 2.3) | **P1 — MVP** |
| F1.9 | Đối chiếu chéo nhãn mô hình ↔ loài API | So tiền tố nhãn với tên loài, hạ giọng khi lệch (mục 9.42) | **P2 — Nâng cao** |
| F1.10 | Trường `coverage` và câu phạm vi | Xử lý 5 loài một chiều (mục 2.4) | **P1 — MVP** |
| F1.11 | Overlay hướng dẫn chụp lá | Một lá, nền trơn — kéo ảnh về gần phân bố train | **P1 — MVP** |
| F2.5 | Seed 65 cây nạp sẵn khi cài | 4 file JSON trong `assets/`, seed qua repository (mục 6.1) | **P1 — MVP** |
| F2.6 | Cascade đối chiếu loài 6 bậc | gbif_id / gbif_matched_id → tên chuẩn hoá → alias → chi → họ → không | **P1 — MVP** |
| F2.7 | Placeholder ảnh + cache | Icon lá khi chưa tải được ảnh; Coil disk cache warm dần (mục 6.2) | **P1 — MVP** |
| F3.5 | Hệ số mùa cho lịch nhắc tưới | Giãn khoảng cách tưới vào mùa lạnh (mục 6.3) — **đề xuất** | **P2 — Nâng cao** |
| F5.3 | Hiển thị bậc đối chiếu trên giao diện | Phân biệt rõ hướng dẫn cho loài / chi / họ | **P1 — MVP** |

---

## 5. Màn Kết quả nhận dạng — bảy biến thể (thay thế mục 6.1 của v3)

v3 mô tả ba trạng thái. Tính đủ các nhánh ở mục 2.5 thì có bảy biến thể hiển thị (`coverage` một chiều có hai câu khác nhau). Thiết kế: artboard 05a–05h trên canvas UI (link trong `CLAUDE.md`). *(cập nhật 01/11)*

| **Biến thể** | **Card loài** | **Card bệnh** |
| --- | --- | --- |
| 05a Đang xử lý | Skeleton | Skeleton — giữ kết quả nhánh B trong ViewModel, chưa render (mục 2.3) |
| 05b `full`, có bệnh | Tên thường + tên khoa học + % + top-3 khác + bậc đối chiếu (F5.3) | Tên bệnh + mức độ + độ chắc chắn **bằng chữ** + nút "Xem cách xử lý" |
| 05d `full`, nhãn `_healthy` | Như trên | Card xanh "Cây khoẻ mạnh", không banner |
| 05e `full`, không đạt hai ngưỡng | Như trên | "Có dấu hiệu bất thường nhưng chưa xác định rõ" + gợi ý chụp lại gần hơn |
| 05f / 05g `coverage` một chiều | Như trên | Câu phạm vi theo mục 2.4 — **không kết luận** |
| 05h Loài ngoài 19 loài | Như trên | "Chưa hỗ trợ chẩn đoán bệnh cho loài này" — trạng thái đúng, không phải lỗi |
| 05c Mất mạng | Banner "Không nhận dạng được loài — kiểm tra kết nối" + nút Thử lại | Kết quả nhánh B + "Chưa xác minh được loài. Lá này có phải của [loài theo tiền tố nhãn] không?" (Đúng / Không phải) + nút "Lưu tạm vào vườn" |
| 05c Hết quota | Banner "Hết lượt nhận dạng loài hôm nay — thử lại vào ngày mai" | Như dòng mất mạng |

**Khi API lỗi, vẫn phải gate theo `coverage`.** Lấy loài từ tiền tố nhãn mô hình (`blueberry_` → Việt quất), tra `coverage` qua `plants.model_prefix`, áp ràng buộc mục 2.4 và hai ngưỡng mục 2.5 như bình thường. Nếu không, lá việt quất chụp lúc mất mạng sẽ hiện "khoẻ mạnh". Người dùng chọn "Không phải" → chuyển sang biến thể 05h.

Các màn còn lại giữ nguyên wireframe đã mô tả ở phiên bản 2.

---

## 6. Thiết kế cơ sở dữ liệu — bảy bảng

| **Bảng** | **Nhóm** | **Nguồn dữ liệu** | **Tính năng liên quan** |
| --- | --- | --- | --- |
| `plants` | Seed + Cache | 65 bản ghi nạp sẵn, tăng thêm khi Pl@ntNet trả loài mới | F2.1, F5.1, F5.2 |
| `plant_aliases` | Tĩnh | 1198 synonym cấp loài sinh từ GBIF (**mới ở v4**) | F2.6 |
| `plant_care` | Tĩnh | JSON tự soạn, 65 cây (gồm 19 loài của mô hình) | F2.2, F2.4, F3.3 |
| `diseases` | Tĩnh | JSON tự soạn, 54 dòng theo `classes.json` | F1.3, F2.3 |
| `my_plants` | Động | Người dùng tạo | F3.1, F3.3 |
| `care_logs` | Động | Người dùng tạo | F3.2, F3.4 |
| `scan_history` | Động | App ghi tự động mỗi lần scan | F4.1 |

**Cột bắt buộc của `plants`:**

| Cột | Index | Vì sao |
| --- | --- | --- |
| `gbif_id` | Có | Bậc 1 cascade — mã của tên chuẩn |
| `gbif_matched_id` | Có | Bậc 1 cascade — mã của tên nhập khi tên đó là synonym; `null` với 62/65 cây (**mới 28/10**) |
| `input_name` | Có | Khoá nối với `plant_care` (**mới 28/10**) |
| `scientific_name_normalized` | Có | Bậc 2 cascade |
| `coverage` | — | `full` / `healthy_only` / `disease_only` / `null` cho F1.10 |
| `model_prefix` | — | Nối loài với nhãn mô hình |

**Cột chính của `plant_care`** (phục vụ tính toán, không chỉ hiển thị):

| Cột | Kiểu | Dùng cho |
| --- | --- | --- |
| `water_interval_days` | int 1–21 | F3.3 tính lịch nhắc tưới (qua hệ số mùa ở 6.3) |
| `light_level` | enum `direct_full` / `direct_partial` / `indirect_bright` / `low_tolerant` | Onboard quiz lọc cây phù hợp |
| `care_level` | enum `easy` / `medium` / `hard` | Onboard quiz |
| `toxic_to_pets` | bool | Lọc "an toàn với thú cưng" — 35/65 cây có độc |
| `temp_min_c`, `temp_max_c`, `humidity` | int / enum | Cảnh báo theo mùa, lọc |
| `*_note` | text | Hiển thị |

*Cấu hình bắt buộc giữ nguyên: `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` đặt ở cấp cao nhất của `app/build.gradle.kts`.*

### 6.1. Cơ chế nạp dữ liệu seed

**Bốn file trong `assets/`:**

| File | Nguồn | Số bản ghi |
| --- | --- | --- |
| `plants_seed.json` | `build_seed.py` sinh + 4 mô tả sửa tay | 65 |
| `plant_aliases.json` | `build_seed.py` sinh | 1198 |
| `plant_care.json` | tự viết | 65 |
| `diseases.json` | tự viết | 54 |

Dùng `assets/` chứ không dùng `res/raw/` — assets cho phép tên file có dấu gạch dưới và đọc theo đường dẫn.

**Ba cách nạp, và lý do chọn cách C:**

| | Cách | Ưu | Nhược |
| --- | --- | --- | --- |
| A | `createFromAsset()` — ship sẵn file `.db` | Nhanh nhất, không parse | Mỗi lần đổi schema phải build lại `.db`; Room đối chiếu schema prepackaged với entity, lệch identity hash là **crash runtime** |
| B | `RoomDatabase.Callback.onCreate()` | Gọn về mặt khái niệm | **Không dùng được DAO trong đó** — database chưa mở xong, gọi DAO sẽ deadlock. Phải viết SQL thô |
| C | **Seed từ repository lúc mở app lần đầu** | Dùng DAO bình thường, dễ test, dễ chạy lại | Cần kiểm tra bảng rỗng |

Loại A vì còn nhiều tuần phát triển với 7 bảng — mỗi lần thêm một cột là phải regenerate `.db`, và lỗi hiện ra lúc chạy chứ không phải lúc build. Loại B vì với 4 file JSON và gần 1400 bản ghi, viết SQL thô là tự làm khổ mình.

**Khung cách C:**

```kotlin
suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
    if (plantDao.count() > 0) return@withContext        // đã seed

    val plants   = readAsset<List<PlantSeed>>("plants_seed.json")
    val aliases  = readAsset<List<AliasSeed>>("plant_aliases.json")
    val care     = readAsset<List<CareSeed>>("plant_care.json")
    val diseases = readAsset<List<DiseaseSeed>>("diseases.json")

    db.withTransaction {                                // một transaction cho cả bốn
        plantDao.insertAll(plants.map { it.toEntity() })
        aliasDao.insertAll(aliases.map { it.toEntity() })
        careDao.insertAll(care.map { it.toEntity() })
        diseaseDao.insertAll(diseases.map { it.toEntity() })
    }
}
```

Gọi từ `Application.onCreate` trong một coroutine, hoặc từ splash screen.

**Phép nối `plant_care` ↔ `plants`:**

```kotlin
careSeed.scientificName == plantSeed.inputName
```

Không nối qua `scientific_name` của `plants`: với 3 cây đã đổi tên chuẩn (mục 3.5), hai giá trị đó khác nhau.

**Bốn ràng buộc:**

1. **Một transaction cho cả bốn file.** Seed được một nửa rồi crash sẽ để DB ở trạng thái `count() > 0` nhưng thiếu dữ liệu, và mọi lần mở sau đều bỏ qua seed. Lỗi im lặng, rất khó tìm.
2. **Dùng `plantDao.count() > 0`, không dùng cờ SharedPreferences.** Cờ và DB có thể lệch nhau nếu người dùng clear data.
3. **Thêm `seed_version`.** Khi sửa `diseases.json` giữa kỳ, người đã cài app không nhận được bản mới. Lưu một hằng số version trong code, so với giá trị lưu trong DB, lệch thì re-seed các bảng tĩnh.
4. **Nối `plant_care` qua `input_name`**, như trên.

### 6.2. Ảnh minh hoạ cây — cần mạng lần đầu

`build_seed.py` lưu `image_url` trỏ tới thumbnail Wikipedia, không tải ảnh về. Coil tải từ URL lúc hiển thị. Hệ quả: **mở app lần đầu không có mạng thì Catalog hiện cây không có ảnh.** Ngoài ra 4/65 cây không có ảnh nào.

Đã cân nhắc bundle 65 thumbnail WebP (~2,5 MB) vào assets để offline hoàn toàn, nhưng **không chọn**: tốn 2,5 MB APK cộng một buổi kiểm license từng ảnh, cho một trạng thái người dùng hiếm khi ở trong.

**Phương án đã chốt:**
- Nói đúng trong tài liệu và trong app: phần chữ offline đầy đủ, ảnh cần mạng lần đầu
- Placeholder icon lá tử tế khi chưa có ảnh — không phải ô xám trống
- Coil disk cache tự warm dần, lần sau xem lại là có ảnh

### 6.3. Hệ số mùa cho lịch nhắc tưới — đề xuất

**Vấn đề.** `water_interval_days` trong `plant_care.json` viết theo khí hậu ấm ẩm. Nhưng Hà Nội có mùa đông lạnh khô: cùng một cây lưỡi hổ, tháng 7 tưới 3 tuần một lần thì tháng 1 phải 5–6 tuần. Nếu F3.3 nhắc theo số cố định quanh năm, **mùa đông app sẽ nhắc tưới quá nhiều** — trong khi tưới thừa là nguyên nhân chết số một của cây trong nhà. App sẽ gây ra đúng cái nó định ngăn.

**Đề xuất.** Người dùng chọn miền ở onboarding (Bắc / Nam; miền Trung chọn bên gần hơn). Khoảng cách tưới thực tế:

```
interval = max(1, round(water_interval_days × hệ_số(miền, tháng)))
```

| Miền | Tháng | Hệ số |
| --- | --- | --- |
| Bắc | 5–9 | ×1,0 |
| Bắc | 3, 4, 10 | ×1,25 |
| Bắc | 11–2 | ×1,6 |
| Nam | cả năm | ×1,0 |

**Phạm vi:** một hàm thuần trong tầng domain, khoảng 10 dòng, viết unit test dễ. Không đổi schema — chỉ cần lưu miền trong cài đặt người dùng. Hệ số là điểm khởi đầu; người dùng vẫn có nút "Đã tưới" và "Hoãn 1 ngày" như cũ.

**Trạng thái:** đã chốt 09/11 (mục 9.36) — dùng đúng bảng trên, mặc định miền Bắc cho tới khi Onboarding có bước chọn miền.

---

## 7. Timeline

Khối lượng thêm rơi gọn vào ô "soạn JSON preload" đã có sẵn ở tuần 2 của Người B. Không thay đổi mốc tổng thể.

| **Giai đoạn** | **Thời gian** | **Nội dung chính** |
| --- | --- | --- |
| Setup | Đã xong 01/10 | Khởi tạo project, cấu hình Gradle, Git, repo GitHub |
| P1 (phần 1) | Tuần 1 | Package structure, Hilt, Theme, Navigation 9 route, Room schema (7 bảng) |
| P1 (phần 2) | Tuần 2 | CameraX, tích hợp Pl@ntNet, tích hợp TFLite + 3 bước kiểm chứng, ~~dựng seed + soạn `plant_care.json`/`diseases.json`~~ **(xong 26/10)**, cơ chế seed (6.1), màn Kết quả + gate bệnh + `coverage` + xử lý offline |
| P1 (phần 3) | Tuần 3 | Chi tiết cây, Vườn của tôi, nhật ký, nhắc nhở (+ quyết định hệ số mùa), lịch sử scan, hiệu chỉnh ngưỡng |
| P2 | Tuần 4–5 | Onboarding, Catalog + search, timeline chăm sóc, bộ sưu tập, hiển thị quota, đối chiếu chéo F1.9 |
| Bonus | Tuần 6 | Thống kê dashboard, huy hiệu, polish UI/UX |
| Final | Tuần cuối | Test toàn bộ, fix bug, viết báo cáo, chuẩn bị bảo vệ |

**Phân chia công việc:** dựng seed (3.2) và bảng `diseases` (3.3) thuộc Người B — **đã xong**. Gate bệnh (F1.8), `coverage` (F1.10), cascade (F2.6) và cơ chế seed (6.1) thuộc Người A, tuần 2–3.

---

## 8. Rủi ro — bổ sung

Giữ nguyên bảng rủi ro v3, thêm chín dòng:

| **Rủi ro** | **Mức độ** | **Phương án xử lý** |
| --- | --- | --- |
| Sai preprocessing (chia 255, hoặc resize vuông) | **Cao** | Hai bẫy ghi rõ ở mục 2.2; bước kiểm chứng 3 bắt được cả hai |
| Thứ tự nhãn lệch giữa `classes.json` và `class_info.json` | **Cao** | Lấy thứ tự từ `classes.json`; đối chiếu hai file trước khi dùng làm khoá index |
| Chẩn đoán bịa trên loài ngoài phạm vi | **Cao** | F1.8 — gate bằng kết quả loài, không bao giờ hiển thị bệnh khi chưa xác minh loài |
| Kết luận sai trên 5 loài một chiều | **Cao** | F1.10 — trường `coverage`, chỉ hiển thị câu phạm vi, tuyệt đối không kết luận |
| Seed nửa vời do crash giữa quá trình | **Cao** | Một transaction cho cả 4 file (6.1); guard bằng `count()` chứ không bằng cờ |
| Độ chính xác thực tế thấp hơn con số công bố | Trung bình | F1.11 overlay hướng dẫn chụp; hiển thị cao/trung bình/thấp thay vì %; nói rõ giới hạn trong báo cáo |
| Match hụt do synonym | Trung bình | `plant_aliases` sinh từ GBIF; bậc 1 so cả `gbif_id` và `gbif_matched_id`; test 10 cây seed trước khi bảo vệ |
| Pl@ntNet trả tên chi mới (*Heptapleurum*) cho ngũ gia bì | Thấp | Đưa vào 10 cây test; nếu xảy ra thì thêm tay một dòng alias (3.5) |
| Chạy lại `build_seed.py` ghi đè 4 mô tả sửa tay | Thấp | Ghi chú ở 3.5; hạn chế chạy lại |

---

## 9. Hạng mục đã chốt và còn mở

**Đã chốt:**

1. **Mô hình:** `KumarjitC/plantulus-doctor`, 54 lớp, 19 loài. Preprocessing theo `preprocessing.json`. *(23/10)*
2. **Dựng seed bằng script,** trục GBIF thay vì `/species/align`. Script: `build_seed.py`, đặt ở `tools/seed/`. *(23/10)*
3. **Giữ 5 loài một chiều trong whitelist** nhưng chỉ hiển thị câu phạm vi — F1.10. *(23/10)*
4. **Ngưỡng:** hai tiêu chí `top1 ≥ 0.50` và `top1 − top2 ≥ 0.20`, hiệu chỉnh ở tuần 3. *(23/10)*
5. **Danh sách 65 cây:** `leaflens_seed_plants.csv`. *(23/10)*
6. **Cơ chế seed:** cách C — repository lúc mở app lần đầu, một transaction, guard bằng `count()`, có `seed_version`. *(26/10)*
7. **Ảnh cần mạng lần đầu** — không bundle thumbnail; placeholder + Coil disk cache. *(26/10)*
8. **Dữ liệu seed hoàn tất:** 4 file assets, 65/65 cây có mô tả tiếng Việt. *(26/10)*
9. **Tên synonym:** seed dùng tên chuẩn GBIF; CSV giữ tên cũ; thêm cột `gbif_matched_id`; bậc 1 cascade so cả hai cột. *(28/10)*
10. **Nối `plant_care` ↔ `plants` qua `input_name`.** *(28/10)*
11. **Guard seed bằng bảng `seed_meta`** thay cho `count()`: một dòng version ghi trong cùng transaction với dữ liệu, có dòng là chắc chắn đã seed đủ. Sửa file seed thì tăng `SeedRepository.SEED_VERSION`. DB có 8 bảng (7 bảng mục 6 + `seed_meta`). *(30/10)*
12. **Độ chắc chắn bệnh hiển thị bằng chữ:** *cao* khi `top1 ≥ 0.80` và `top1 − top2 ≥ 0.40`; *trung bình* khi đạt đúng hai ngưỡng ở mục 9.4; không đạt → biến thể "chưa xác định rõ", nên không có mức *thấp*. Hiệu chỉnh cùng ngưỡng ở tuần 3. *(01/11)*
13. **Màn Kết quả có bảy biến thể** (mục 5). Card bệnh chờ card loài, kể cả ở màn đang xử lý. *(01/11)*
14. **Mất mạng: tự xác nhận loài theo tiền tố nhãn mô hình**, gate `coverage` theo tiền tố đó (mục 5). *(01/11)*
15. **Giữ nút "Lưu tạm vào vườn", không tự tra cứu lại khi có mạng** — không dùng WorkManager; người dùng thử lại từ màn Lịch sử. Kéo theo `my_plants.scientificName` cho phép null và cột `sourceScanId` trỏ về `scan_history` (xoá lần quét thì về null, cây vẫn giữ) để điền loài khi thử lại (DB v4). *(01/11)*
16. **Luôn gửi `organs=leaf` cho Pl@ntNet**, bỏ chip "Chụp lá / Chụp cả cây": cả luồng đã yêu cầu chụp một lá (F1.11), ảnh cả cây là đầu vào tồi cho mô hình bệnh. *(01/11)*
17. **Hết quota có câu riêng**, không dùng "kiểm tra kết nối" (mục 5). *(01/11)*
18. **`classes.json` và mô hình đã xác minh xong** — đóng mục còn mở cũ. sha256 của `.tflite` trong assets trùng bản trên Hugging Face (`3f9b1ef6…`); `classes.json` giống hệt bản HF, `class_info.json` cùng thứ tự nên Phụ lục A dùng được. Bước 1–2 mục 2.2 kiểm lúc nạp mô hình (sai thì dừng hẳn); bước 3 là `DiseaseClassifierTest`: lá PlantVillage ở index 7, 30, 47 ra đúng nhãn, top-1 ≈ 0.90–0.91 (đúng mức README mô hình nêu do label smoothing). *(01/11)*
19. **Chạy mô hình bằng LiteRT 2.2.0** (`org.tensorflow.lite.Interpreter`), không dùng TFLite Support Library — tiền xử lý tự viết bằng `Bitmap` để tránh hẳn hai bẫy mục 2.2. LiteRT 2.3.x biên dịch bằng Kotlin 2.4, project đang ở Kotlin 2.2. *(01/11)*
20. **Top-1 Pl@ntNet < 0.20 → "chưa xác minh được loài"**, dùng chung luồng hỏi xác nhận của 05c (không banner mất mạng). Hiệu chỉnh ở tuần 3. *(02/11)*
21. **Ngưỡng kết luận áp cho cả nhãn `_healthy`**: báo "khoẻ mạnh" khi mô hình lưỡng lự là rủi ro lớn nhất (người dùng không xử lý). *(02/11)*
22. **Cascade chỉ so với cây seed** (`inputName IS NOT NULL`). Loài cache từ API cũng có `gbifId`; không lọc thì lần scan sau khớp bậc 1 vào chính dòng cache, không có care lẫn coverage. *(02/11)*
23. **Bậc 4 (chi) có số liệu chăm sóc chỉ khi chi có đúng 1 cây seed** ("lấy theo X cùng chi"); chi nhiều cây (Dracaena, Ficus, Solanum…) chỉ liệt kê cây cùng chi. **Bậc 5 (họ) không có số liệu**, chỉ tên họ + cây cùng họ. *(02/11)*
24. **Gate mở khi khớp bậc 1–3 vào cây có `model_prefix`**; ngoại lệ duy nhất ở bậc 4 là chi *Opuntia* → `cactus` (`DiagnosisPolicy.GENUS_LEVEL_GATES`). *(02/11)*
25. **Gate mở cho loài A nhưng nhãn top-1 thuộc loài B → "chưa xác định rõ"** (05e). F1.9 ở P2 thay bằng câu "triệu chứng giống bệnh X trên B" — đã làm, xem mục 42. *(02/11)*
26. **Tách loài từ nhãn bằng tiền tố dài nhất** trong tập `model_prefix`, không cắt ở dấu `_` đầu tiên (`cherry_including_sour_…`, `money_plant_…`, `pepper_bell_…`). *(02/11)*
27. **Chuẩn hoá tên runtime (`ScientificName`) khớp 100% `normalize_key` của `build_seed.py`** trên 1263 tên, kiểm cả trên JVM lẫn regex ICU của Android (cờ `(?U)` không dùng được trên Android). *(02/11)*
28. **`scan_history` lưu kết quả thô** (top loài Pl@ntNet, top-3 nhãn bệnh, loài người dùng chọn, câu trả lời xác nhận) và **tính lại** `Diagnosis` mỗi lần mở: hiệu chỉnh ngưỡng ở tuần 3 thì lịch sử cũ tự theo; mở lại lần quét cũ không tốn quota, không chạy lại mô hình. DB v5. *(02/11)*
29. **Ảnh quét lưu ở `filesDir/scans/`**, không ở `cacheDir` — hệ thống có thể xoá cache, Lịch sử và Vườn mất ảnh gốc. *(02/11)*
30. **Chạm loài trong "Khả năng khác" = chọn làm loài đúng**: cascade + gate tính lại theo loài đó, coi như đã xác nhận (bỏ qua ngưỡng điểm ở mục 20). *(02/11)*
31. **Timeout Pl@ntNet 20 giây** → 05c. `PlantRepositoryImpl` không được nuốt `CancellationException`, nếu không timeout không bao giờ chạy. *(02/11)*
32. **Banner 05c theo loại lỗi**: mất mạng "Kiểm tra kết nối rồi thử lại"; hết quota "Hết lượt nhận dạng loài hôm nay — thử lại vào ngày mai" (không nút Thử lại); Pl@ntNet không nhận ra loài (HTTP 404 / danh sách rỗng, `NOT_FOUND`) "Chụp lại một lá, rõ nét, trên nền trơn" (không nút Thử lại); timeout / lỗi server "Dịch vụ nhận dạng đang chậm hoặc lỗi — thử lại sau". *(02/11)*
33. **Bottom nav chỉ ở 4 tab**; Scan, Kết quả, Chi tiết là màn toàn trang như thiết kế. *(02/11)*
34. **"Thêm vào vườn" / "Lưu tạm vào vườn" ghi ngay vào `my_plants`** (biệt danh = tên hiển thị, ảnh = ảnh quét, `sourceScanId`); màn Vườn ở tuần 3 chỉ cần đọc và sửa. *(02/11)*
35. **"Xem cách xử lý" mở bottom sheet** Triệu chứng / Cách xử lý / Phòng ngừa từ `diseases.json` (artboard 05i). *(02/11)*
36. **Hệ số mùa (6.3) áp dụng như bảng đề xuất**, chỉ nhân vào số ngày theo hướng dẫn của loài; số ngày người dùng tự đặt giữ nguyên. Miền lưu trong cài đặt (`SettingsRepository`), **mặc định miền Bắc**; chưa có Onboarding nên tạm đổi ở bảng Nhắc tưới. *(09/11)*
37. ~~**Nhắc tưới bằng `AlarmManager.setWindow` (lệch tối đa 10 phút), không xin `SCHEDULE_EXACT_ALARM`**~~ — phần báo thức thay bằng mục 39; phần thông báo, nhắc lại và hai nút giữ nguyên: Android 14+ bắt người dùng tự bật quyền này, Google Play chỉ cho `USE_EXACT_ALARM` với app báo thức/lịch. Chỉ xin `POST_NOTIFICATIONS` (khi lưu lịch nhắc, hoặc từ banner ở màn Vườn). Trễ lịch thì nhắc lại mỗi ngày cùng giờ tới khi tưới; thông báo có nút "Đã tưới" và "Hoãn 1 ngày". *(09/11)*
38. **Từ DB v6 đổi schema phải có `Migration`** (vườn và nhật ký là dữ liệu thật); chỉ DB v1–4 còn được xoá làm lại. v6 thêm `my_plants.reminderMinuteOfDay` (mặc định 480 = 08:00) và `snoozedUntil`. *(09/11)*
39. **Nhắc đúng giờ khi có quyền `SCHEDULE_EXACT_ALARM`** (thay phần báo thức của mục 37). Thử trên máy, thông báo hẹn 20:10 tới lúc 20:20: Android 12+ không cho cửa sổ `setWindow` ngắn hơn 10 phút, nên muốn sát giờ phải dùng báo thức chính xác. Có quyền thì `setExactAndAllowWhileIdle`; chưa có (Android 14+ mặc định tắt, không có hộp thoại xin) thì vẫn `setWindow` 10 phút, và bảng Nhắc tưới hiện dòng "Nhắc đúng giờ — Bật" mở trang Cài đặt "Báo thức và lời nhắc". Bật xong, hệ thống gửi `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` và `ReminderBootReceiver` hẹn lại cả vườn. Không dùng `USE_EXACT_ALARM` (Google Play chỉ cho app báo thức/lịch). *(10/11)*
40. **Onboarding 3 bước = 2 trang giới thiệu (nhận dạng loài, phát hiện bệnh) + 1 trang "Vườn của bạn"** (chọn miền, bật thông báo, bật nhắc đúng giờ — đều không bắt buộc). **Không hỏi tên**: app không có tài khoản; lời chào Trang chủ theo buổi, không tên. Hiện một lần (cờ `onboarding_done` trong SharedPreferences, ghi cả khi "Bỏ qua"); mở app từ thông báo nhắc tưới thì không chặn bằng Onboarding. *(11/11)*
41. **F1.6 — lượt Pl@ntNet còn lại hiện ở màn Scan**, một dòng dưới nút chụp ("Còn N lượt nhận dạng loài hôm nay"), luôn hiện; dưới 50 lượt thì đổi màu cảnh báo, hết lượt thì nói rõ vẫn kiểm tra bệnh được. Số lấy từ `remainingIdentificationRequests` của lần gọi gần nhất, là quota của cả API key chứ không riêng người dùng. Lưu kèm ngày (giờ máy), sang ngày khác thì ẩn tới lần gọi đầu tiên — chưa rõ giờ Pl@ntNet reset, nên có thể ẩn bớt nhưng không hiện số sai. HTTP 429 ghi 0; 404 không cập nhật (không đọc body lỗi). Thiết kế không có chỗ cho quota. *(29/11)*
42. **F1.9 — nhãn lệch loài thành biến thể `Lookalike`**: gate mở cho A, nhãn top-1 là bệnh của B và đạt đúng hai ngưỡng mục 9.4 → "Triệu chứng giống [bệnh X] trên [B]" + "Chỉ để tham khảo · chưa khớp loài A", có nút "Xem cách xử lý" (sheet bệnh X, ghi loài B). Không đạt ngưỡng, hoặc nhãn là `_healthy` của B → vẫn 05e (lý do như 9.21). Không phải kết luận: không gắn trạng thái bệnh ở Vườn, không có chip bệnh ở Lịch sử. Trùng loài giữ nguyên 05b/05d, không hạ ngưỡng. Canvas chưa có artboard; tạm dùng card cam của 05b với icon dấu hỏi. *(29/11)*
43. **F4.2 — bộ sưu tập yêu thích = chip "Yêu thích" ở Danh mục**, không thêm màn hay tab. Đánh dấu bằng nút trái tim trên ảnh đầu màn Chi tiết cây (artboard PlantDetail vẽ dấu trang, đổi sang trái tim theo yêu cầu; đã lưu thì tim đỏ); lưu theo `gardenTarget` (cây seed khi khớp bậc 1–3, không thì loài gốc), nên loài đã quét ngoài 65 cây cũng lưu được và hiện ở nhóm "Đã quét" của chip. Bảng riêng `favorites(scientificName, createdAt)`, **không khoá ngoại** sang `plants` để re-seed không xoá dữ liệu người dùng. DB v8, có `MIGRATION_7_8`. *(29/11)*
44. **F6.1 chuỗi ngày chăm cây + F6.2 huy hiệu.**
    - **Ngày tính vào chuỗi = ngày đúng lịch:** cuối ngày D không cây nào quá hạn tưới; ngày không có cây tới hạn vẫn tính. Với từng cây đã có trong vườn vào D: mốc = lần tưới (nhật ký `WATER`) gần nhất tới hết D, chưa tưới thì ngày thêm vào vườn; hạn = mốc + khoảng tưới theo tháng của D (hệ số mùa 6.3); hạn ≤ D là trễ. Cây tính giống "Cần chăm hôm nay" (mọi cây có lịch, kể cả tắt nhắc).
    - **Hôm nay** có cây tới hạn chưa tưới thì chưa cộng nhưng chưa đứt: hiện chuỗi tới hôm qua + "Tưới [cây] hôm nay để giữ chuỗi". Vườn trống thì không có chuỗi. Ngày trước cây đầu tiên không tính; kỷ lục xét tối đa 365 ngày. Hàm thuần `CareStreak.compute`, không lưu gì theo ngày.
    - **Gần đúng có chủ ý:** "Hoãn 1 ngày" không giữ chuỗi; số ngày tự đặt áp cho cả quá khứ.
    - **10 huy hiệu:** Lần quét đầu tiên, Cây đầu tiên, Khu vườn nhỏ (5 cây cùng lúc), Nhà thực vật học (10 loài đã quét), Bác sĩ cây (lần đầu ra 05b), Chữa lành (nhật ký `TREAT` đầu tiên), Nhật ký ảnh (5 ảnh), Chuỗi 3 / 7 / 30 ngày (theo kỷ lục). Mở rồi giữ mãi. Bảng `badges(id, unlockedAt, seenAt)`, DB v9, `MIGRATION_8_9`. `AchievementTracker` chạy suốt vòng đời app, đủ điều kiện thì ghi; lần chạy đầu sau khi cập nhật mở một lượt mọi huy hiệu đã đủ.
    - **UI:** thẻ chuỗi cuối Trang chủ theo artboard Home (ô vàng + dấu tick), bấm mở màn Huy hiệu (chuỗi hiện tại, kỷ lục, lưới 2 cột; chưa mở thì xám kèm điều kiện và tiến độ "3/5 cây"). Huy hiệu mới báo bằng một hộp chúc mừng ở gốc giao diện, mở cùng lúc thì gộp; đóng hộp thì ghi `seenAt`. Canvas chưa có artboard màn Huy hiệu và hộp chúc mừng.
    - **Ngoài phạm vi:** thông báo hệ thống cho huy hiệu, nhắc bón phân, chia sẻ huy hiệu. *(17/12)*
45. **F6.1 thống kê tiến trình = màn "Tiến trình"**, thay màn Huy hiệu của 9.44 (không thêm tab; lối vào vẫn là thẻ chuỗi ở Trang chủ, "Xem huy hiệu" ở hộp chúc mừng mở màn này và cuộn tới lưới huy hiệu). Thứ tự: chuỗi + kỷ lục → lịch tháng → chip 7 ngày / 30 ngày / Tất cả (mặc định 30) → tỉ lệ đúng lịch → hoạt động chăm sóc → quét và sức khoẻ → theo từng cây → huy hiệu.
    - **Nguồn chung:** `CareHistory` dựng lại trạng thái từng ngày từ vườn + nhật ký tưới; chuỗi (9.44) và thống kê cùng dùng, nên hai con số không thể mâu thuẫn. Không thêm bảng, không migrate.
    - **Tỉ lệ ngày đúng lịch** = ngày đúng lịch / ngày đã có cây trong khoảng xem; hôm nay chỉ tính khi đã đúng lịch. Mẫu số ngắn hơn khoảng xem thì ghi "Trong N ngày đã có cây". Chip 7/30 so với kỳ liền trước bằng điểm phần trăm ("↑ 10% so với 30 ngày trước"), kỳ trước chưa có cây thì không so. "Tất cả" = từ cây đầu tiên, tối đa 365 ngày.
    - **Lịch tháng:** xanh = đúng lịch, cam = có cây trễ, viền cam = hôm nay còn cây chưa tưới, trống = chưa có cây/chưa tới, chấm = có tưới. Chuyển tháng độc lập với chip, lùi tối đa 12 tháng và không trước tháng có cây đầu tiên.
    - **Hoạt động chăm sóc:** số mục nhật ký theo loại + số mục có ảnh; cột số lần tưới theo ngày (7 ngày), tuần từ thứ hai (30 ngày), tháng (Tất cả). Cây đã xoá mất cả nhật ký nên không còn trong số liệu.
    - **Quét và sức khoẻ:** số lần quét, số loài, kết luận tính lại từ kết quả thô (9.28); tỉ lệ khoẻ/có bệnh chỉ trên hai kết luận chắc chắn, còn lại là "chưa kết luận"; bệnh gặp nhiều nhất. "Tất cả" với quét là 365 ngày, kể cả trước cây đầu tiên.
    - **Theo từng cây:** tỉ lệ đúng lịch riêng (từ ngày thêm vào vườn), số lần tưới, lần tưới gần nhất, số ngày trong vườn; tỉ lệ thấp nhất lên đầu kèm "Cần để ý: X trễ N ngày"; cây chưa có lịch xuống cuối, không có tỉ lệ. Bấm mở Chi tiết cây trong vườn.
    - **Ngoài phạm vi:** xu hướng sức khoẻ của từng cây theo thời gian (lần quét chưa gắn với cây, trừ lần quét tạo ra cây), xuất/chia sẻ thống kê, lịch bón phân. Canvas chưa có artboard màn Tiến trình. *(17/12)*

**Còn mở:**

1. ~~Xác minh thứ tự `classes.json`~~ — xong, xem mục 18.
2. **Scan thử 10 cây seed**, bắt buộc có ngũ gia bì, lưỡi hổ, ớt chuông.
3. ~~Chốt hệ số mùa~~ — xong, xem mục 36.
4. **Hiệu chỉnh ngưỡng** bằng 20–30 ảnh lá thật, tuần 3.
5. **Rà nội dung `diseases.json`** với tài liệu bảo vệ thực vật Việt Nam: tên bệnh, nhóm hoạt chất được phép dùng.
6. **Rà tên tiếng Việt trong CSV** — vạn niên thanh (*Dieffenbachia* hay *Aglaonema*?), bạc hà, tên thương mại các loại sen đá.

---

## Phụ lục A — 54 nhãn của mô hình

Thứ tự dưới đây lấy từ `class_info.json`. **Phải đối chiếu lại với `classes.json`** trước khi dùng làm khoá index — `classes.json` mới là thứ tự output thật.

```
aloe_anthracnose
aloe_healthy
aloe_leafspot
aloe_rust
aloe_sunburn
apple_apple_scab
apple_black_rot
apple_cedar_apple_rust
apple_healthy
blueberry_healthy
cactus_dactylopius_opuntia
cactus_healthy
cherry_including_sour_healthy
cherry_including_sour_powdery_mildew
corn_maize_cercospora_leaf_spot_gray_leaf_spot
corn_maize_common_rust
corn_maize_healthy
corn_maize_northern_leaf_blight
grape_black_rot
grape_esca_black_measles
grape_healthy
grape_leaf_blight_isariopsis_leaf_spot
money_plant_bacterial_wilt_disease
money_plant_healthy
money_plant_manganese_toxicity
orange_haunglongbing_citrus_greening
peach_bacterial_spot
peach_healthy
pepper_bell_bacterial_spot
pepper_bell_healthy
potato_early_blight
potato_healthy
potato_late_blight
raspberry_healthy
snake_plant_anthracnose
snake_plant_healthy
snake_plant_leaf_withering
soybean_healthy
spider_plant_fungal_leaf_spot
spider_plant_healthy
spider_plant_leaf_tip_necrosis
squash_powdery_mildew
strawberry_healthy
strawberry_leaf_scorch
tomato_bacterial_spot
tomato_early_blight
tomato_healthy
tomato_late_blight
tomato_leaf_mold
tomato_septoria_leaf_spot
tomato_spider_mites_two_spotted_spider_mite
tomato_target_spot
tomato_tomato_mosaic_virus
tomato_tomato_yellow_leaf_curl_virus
```

**19 loài • 37 lớp bệnh • 17 lớp `healthy`.** Cà chua chiếm 10 lớp. Năm loài cây trong nhà (nha đam, xương rồng, trầu bà, lưỡi hổ, cỏ lan chi) chiếm 16 lớp. Năm loài một chiều: blueberry, raspberry, soybean (chỉ `healthy`); orange, squash (chỉ bệnh).

---

## Phụ lục B — Tài liệu đi kèm

| File | Vị trí trong repo | Nội dung |
| --- | --- | --- |
| `leaflens_seed_plants.csv` | `tools/seed/` | Danh sách 65 cây — tên Việt, tên khoa học, `model_prefix`, `coverage`, ghi chú |
| `build_seed.py` | `tools/seed/` | Script dựng seed v1.1: GBIF → Wikidata → Wikipedia. Chỉ thư viện chuẩn |
| `seed_report.md` | `tools/seed/` | Báo cáo lần chạy seed — tên đã đổi, alias bị loại |
| `plants_seed.json` | `app/src/main/assets/` | 65 cây, sinh bởi script + 4 mô tả sửa tay |
| `plant_aliases.json` | `app/src/main/assets/` | 1198 alias |
| `plant_care.json` | `app/src/main/assets/` | Dữ liệu chăm sóc 65 cây |
| `diseases.json` | `app/src/main/assets/` | 54 lớp bệnh, nội dung tiếng Việt |

---

## Phụ lục C — Ứng dụng tham khảo

| **Ứng dụng** | **Nổi bật** | **Học được gì** |
| --- | --- | --- |
| PictureThis | UX mượt, scan nhanh, DB lớn | Flow scan → result → detail rất tốt; phần độc tính với thú cưng |
| PlantNet | Chính là engine LeafLens đang dùng | Cách hiển thị kết quả nhiều loài kèm % tin cậy |
| Seek (iNaturalist) | Gamification tốt, nhận dạng real-time | Huy hiệu + streak giữ người dùng |
| Flora Incognita | Chính xác cao, giao diện đơn giản | UI tối giản nhưng đầy đủ thông tin |

*Ghi chú: phần lớn ứng dụng thương mại trong bảng này cũng dùng kiến trúc remote inference cho nhận dạng loài, vì không gian nhãn quá lớn để chạy on-device. Lựa chọn kiến trúc lai của LeafLens vì vậy phù hợp với thực tiễn ngành.*