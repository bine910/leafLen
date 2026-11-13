**HỌC VIỆN CÔNG NGHỆ BƯU CHÍNH VIỄN THÔNG**

KHOA CÔNG NGHỆ THÔNG TIN

**LeafLens**

Ứng dụng nhận dạng & chăm sóc cây trồng

*Đề tài 30 --- Môn Phát triển ứng dụng di động*

**BÁO CÁO PHÂN TÍCH DỰ ÁN**

**Phiên bản 3 --- Kiến trúc AI lai (Hybrid)**

*Nhóm 2 thành viên • Android (Kotlin + Jetpack Compose) • Cập nhật: 07/10/2026*

**0. Thay đổi so với phiên bản 2**

Phiên bản 2 đặt giả định toàn bộ AI chạy on-device bằng một mô hình TensorFlow Lite tự huấn luyện trên tập PlantVillage. Rà soát lại cho thấy hai vấn đề:

-   PlantVillage chỉ phủ 14 loài cây nông nghiệp (cà chua, ngô, táo, nho, khoai tây...), không có cây cảnh trong nhà --- mâu thuẫn trực tiếp với cả hai persona đã xây dựng.
-   Tự thu thập và huấn luyện một tập cây cảnh Việt Nam tốn ước tính 2 tuần, chiếm 1/3 quỹ thời gian của dự án, trong khi mô hình không phải tiêu chí đánh giá trọng yếu của môn học.
    Phiên bản 3 chuyển sang kiến trúc lai: nhận dạng loài gọi API Pl@ntNet, chẩn đoán bệnh chạy on-device bằng mô hình TFLite có sẵn. Các mục bị ảnh hưởng: 1, 2, 3, 5, 6, 8, 9, 10.

**1. Tổng quan dự án**

LeafLens là ứng dụng Android giúp người dùng nhận dạng cây trồng, chẩn đoán bệnh trên lá, và quản lý việc chăm sóc cây hàng ngày. Ứng dụng không có server riêng: dữ liệu người dùng lưu cục bộ bằng Room, nhận dạng loài gọi dịch vụ Pl@ntNet, chẩn đoán bệnh chạy hoàn toàn trên thiết bị.
 
-----------------------------------------------------------------------------------------------------------------------------------------------
**Thông tin**         **Chi tiết**
  --------------------- -------------------------------------------------------------------------------------------------------------------------
Tên dự án             LeafLens --- Nhận dạng & Chăm sóc cây trồng

Đề tài                Đề 30 --- Nhận dạng cây qua ảnh

Môn học               Phát triển ứng dụng di động (Mobile App Development)

Trường                Học viện Công nghệ Bưu chính Viễn thông (PTIT)

Số thành viên         2 người

Nền tảng              Android (Kotlin + Jetpack Compose)

Backend               Không có server riêng. Pl@ntNet API (nhận dạng loài) + TFLite on-device (chẩn đoán bệnh) + Room DB (dữ liệu người dùng)

Yêu cầu mạng          Chỉ cần mạng khi nhận dạng loài. Chẩn đoán bệnh, vườn của tôi, nhật ký, nhắc nhở hoạt động offline

Repository            github.com/bine910/leafLen
-----------------------------------------------------------------------------------------------------------------------------------------------

**2. Kiến trúc AI --- vì sao chọn phương án lai**

Hai tác vụ nhận dạng của ứng dụng có đặc tính rất khác nhau, nên được giải quyết bằng hai cơ chế khác nhau.
 
------------------------------------------------------------------------------------------------------------------------
**Tiêu chí**        **Nhận dạng loài (F1.2)**                                    **Chẩn đoán bệnh (F1.3)**
  ------------------- ------------------------------------------------------------ ---------------------------------------
Không gian nhãn     Rất lớn --- hàng chục nghìn loài                             Hẹp --- khoảng 38 lớp

Khả thi on-device   Không. Mô hình phủ được 50.000 loài quá lớn cho điện thoại   Có. MobileNetV2 nén còn vài MB

Giải pháp chọn      Pl@ntNet API (remote inference)                              TensorFlow Lite (on-device inference)

Chi phí             0đ --- gói Free 500 lượt/ngày                                0đ --- dùng mô hình đã huấn luyện sẵn

Cần mạng            Có                                                           Không
------------------------------------------------------------------------------------------------------------------------

**2.1. Pl@ntNet API**

-   Gói Free: 500 lượt nhận dạng mỗi ngày, không mất phí, đăng ký tại my.plantnet.org.
-   Nhận dạng hơn 50.000 loài --- bao phủ cả cây cảnh trong nhà lẫn cây dại ngoài tự nhiên, nên cả hai persona đều được phục vụ.
-   Mỗi request gửi tối đa 5 ảnh JPG/PNG của cùng một cá thể; trả về danh sách loài xếp theo điểm tin cậy giảm dần, kèm tên khoa học, họ, chi và định danh GBIF/POWO.
-   Là sáng kiến nghiên cứu và giáo dục phi lợi nhuận; có gói Non-profit cấp thêm quota nếu dự án cần.
    **2.2. Mô hình TFLite chẩn đoán bệnh**

-   Dùng mô hình PlantVillage đã huấn luyện sẵn (nguồn: Kaggle / Hugging Face), tải về dạng .tflite, đặt trong app/src/main/assets/.
-   Nhóm không tự huấn luyện. Nếu còn thời gian ở giai đoạn Bonus, có thể fine-tune lại trên Google Colab để tăng độ chính xác.
-   Bắt buộc cấu hình androidResources { noCompress += \"tflite\" } trong build.gradle.kts, nếu không Gradle sẽ nén file và TFLite không map được bộ nhớ.
    **2.3. Luồng xử lý một lần scan**

1\. Người dùng chụp ảnh lá (CameraX) → tiền xử lý: resize, chuẩn hoá, xoay theo EXIF.

2\. Ảnh đi song song hai nhánh:

-   Nhánh A --- gửi lên Pl@ntNet API, nhận về top-5 loài kèm điểm tin cậy.
-   Nhánh B --- đưa vào TFLite, nhận về nhãn bệnh kèm điểm tin cậy.
    3\. Hợp nhất kết quả, hiển thị ở màn Kết quả nhận dạng.

4\. Ghi vào scan_history; nếu loài chưa có trong cache thì lưu vào bảng plants.

*Khi mất mạng: nhánh A thất bại, ứng dụng vẫn hiển thị kết quả chẩn đoán bệnh từ nhánh B và hiện banner \"Không có mạng --- chưa nhận dạng được loài\", kèm nút thử lại.*

**3. Tech Stack**

Các version dưới đây đã được kiểm chứng build thành công ngày 01/10/2026, không phải version mới nhất. Lý do: AGP 9.x dùng built-in Kotlin, không tương thích với KSP mà Hilt và Room đều phụ thuộc.

**3.1. Nền tảng & công cụ build**
 
--------------------------------------------------------------------------------------
**Thành phần**           **Version**        **Ghi chú**
  ------------------------ ------------------ ------------------------------------------
Android Gradle Plugin    8.13.2             Không nâng lên 9.x

Gradle                   8.14.3             Gradle 9.6+ gỡ API nội bộ mà AGP 8.x cần

JDK                      17                 Gradle JVM trong Settings phải đặt là 17

Kotlin                   2.2.10

KSP                      2.3.12             Dùng cho Room và Hilt, không dùng kapt

compileSdk / targetSdk   36

minSdk                   26 (Android 8.0)   Cần cho Notification Channel ở F3.3
--------------------------------------------------------------------------------------

**3.2. Thư viện**
 
-----------------------------------------------------------------------------------------------------------
**Thành phần**        **Công nghệ**                      **Vai trò**
  --------------------- ---------------------------------- --------------------------------------------------
Ngôn ngữ              Kotlin                             Ngôn ngữ chính cho Android

UI Framework          Jetpack Compose (BOM 2026.02.01)   Declarative UI

Architecture          MVVM                               ViewModel → Repository → Data Source

DI                    Hilt 2.58                          Dependency Injection

Database              Room 2.8.5                         Lưu vườn, nhật ký, lịch sử, cache loài

Camera                CameraX 1.5.1                      Chụp ảnh lá/hoa

Nhận dạng loài        Pl@ntNet API                       Remote inference, gói Free 500 lượt/ngày

Networking            Retrofit + OkHttp + Moshi          Gọi Pl@ntNet, upload multipart ảnh

Chẩn đoán bệnh        TensorFlow Lite 2.17               On-device inference, mô hình PlantVillage có sẵn

Image Loading         Coil 3                             Load ảnh tối ưu cho Compose

Navigation            Navigation Compose 2.9.6           Điều hướng giữa các màn hình

Quản lý khoá bí mật   local.properties + BuildConfig     API key không commit lên Git
-----------------------------------------------------------------------------------------------------------

*Lưu ý bảo mật: API key Pl@ntNet đặt trong local.properties (đã nằm trong .gitignore), đọc ra qua buildConfigField. Tuyệt đối không hard-code trong mã nguồn hay commit lên GitHub.*

**4. Personas --- Đối tượng người dùng**

Hai persona giữ nguyên từ phiên bản 2. Việc chuyển sang Pl@ntNet với hơn 50.000 loài làm cả hai persona trở nên khả thi --- điều mà phương án PlantVillage thuần không đáp ứng được.

**Persona A --- Người chăm sóc cây**
 
-----------------------------------------------------------------------------------------
**Thuộc tính**        **Chi tiết**
  --------------------- -------------------------------------------------------------------
Tên                   Lan --- Nhân viên văn phòng, 28 tuổi

Hoạt động             Trồng cây trong nhà, ban công chung cư

Pain point            Cây bị vàng lá, héo mà không biết nguyên nhân

Mục tiêu              Biết cây mình trồng là gì, cách chăm sóc đúng, phát hiện bệnh sớm

Tính năng cần         Scan → chẩn đoán, nhật ký cây, nhắc tưới nước
-----------------------------------------------------------------------------------------

**Persona B --- Người tìm hiểu về cây**
 
---------------------------------------------------------------------------
**Thuộc tính**        **Chi tiết**
  --------------------- -----------------------------------------------------
Tên                   Minh --- Sinh viên năm 3, thích thiên nhiên

Hoạt động             Đi dã ngoại, chụp ảnh cây lạ, tìm hiểu

Pain point            Thấy cây đẹp nhưng không biết tên, đặc điểm

Mục tiêu              Tra cứu nhanh thông tin cây, lưu bộ sưu tập cá nhân

Tính năng cần         Scan nhanh, xem thông tin chi tiết, bộ sưu tập
---------------------------------------------------------------------------

**5. Bảng tính năng chi tiết (v3)**

Ba giai đoạn triển khai: P1 -- MVP, P2 -- Nâng cao, Bonus.

**F1 --- Nhận dạng & Chẩn đoán**
 
---------------------------------------------------------------------------------------------------------------
**Mã**   **Tính năng**                         **Ghi chú kỹ thuật**                            **Giai đoạn**
  -------- ------------------------------------- ----------------------------------------------- ----------------
F1.1     Chụp / chọn ảnh lá cây                CameraX + Gallery picker                        P1 -- MVP

F1.2     Nhận dạng loài cây                    Pl@ntNet API, trả top-5 kèm tên khoa học        P1 -- MVP

F1.3     Chẩn đoán bệnh trên lá                TFLite on-device, mô hình PlantVillage 38 lớp   P1 -- MVP

F1.4     Hiển thị % tin cậy + top-3            Điểm tin cậy 0--1 từ cả hai nguồn               P1 -- MVP

F1.5     Xử lý mất mạng / lỗi API              Vẫn hiện kết quả bệnh, banner + nút thử lại     P1 -- MVP

F1.6     Hiển thị quota còn lại trong ngày     Đọc remainingIdentificationRequests             P2 -- Nâng cao

F1.7     Gửi nhiều ảnh cho một lần nhận dạng   Pl@ntNet nhận tối đa 5 ảnh cùng cá thể          Bonus
---------------------------------------------------------------------------------------------------------------

**F2 --- Thông tin chi tiết**
 
-------------------------------------------------------------------------------------------------------------------------
**Mã**   **Tính năng**                          **Ghi chú kỹ thuật**                                     **Giai đoạn**
  -------- -------------------------------------- -------------------------------------------------------- ----------------
F2.1     Thông tin cây (tên, họ, đặc điểm)      Cache từ Pl@ntNet vào Room sau lần tra đầu               P1 -- MVP

F2.2     Hướng dẫn chăm sóc cơ bản              JSON preload tự soạn \~30 cây phổ biến (API không trả)   P1 -- MVP

F2.3     Thông tin bệnh & cách xử lý            JSON preload theo 38 lớp của mô hình                     P1 -- MVP

F2.4     Hướng dẫn chăm sóc chung theo họ cây   Fallback khi loài chưa có trong JSON preload             P2 -- Nâng cao
-------------------------------------------------------------------------------------------------------------------------

**F3 --- Chăm sóc cây (Nhật ký)**
 
-------------------------------------------------------------------------------------------------------
**Mã**   **Tính năng**                           **Ghi chú kỹ thuật**                  **Giai đoạn**
  -------- --------------------------------------- ------------------------------------- ----------------
F3.1     Thêm cây vào \"Vườn của tôi\"           Room entity + ảnh                     P1 -- MVP

F3.2     Nhật ký chăm sóc (tưới, bón, ghi chú)   CRUD log entries                      P1 -- MVP

F3.3     Đặt lịch nhắc tưới / chăm sóc           AlarmManager + Notification Channel   P1 -- MVP

F3.4     Timeline chăm sóc theo thời gian        LazyColumn sắp theo ngày              P2 -- Nâng cao
-------------------------------------------------------------------------------------------------------

**F4 --- Cá nhân hoá**
 
-------------------------------------------------------------------------------------------------
**Mã**   **Tính năng**                        **Ghi chú kỹ thuật**               **Giai đoạn**
  -------- ------------------------------------ ---------------------------------- ----------------
F4.1     Lịch sử scan (History)               Room + timestamp, lưu cả ảnh gốc   P1 -- MVP

F4.2     Bộ sưu tập cây yêu thích             Bookmark / favorite                P2 -- Nâng cao

F4.3     Onboarding (chọn mục tiêu sử dụng)   3 bước giới thiệu                  P2 -- Nâng cao
-------------------------------------------------------------------------------------------------

**F5 --- Danh mục & Tra cứu**
 
--------------------------------------------------------------------------------------------------------
**Mã**   **Tính năng**                   **Ghi chú kỹ thuật**                           **Giai đoạn**
  -------- ------------------------------- ---------------------------------------------- ----------------
F5.1     Danh mục cây (Browse catalog)   Grid + search + filter trên dữ liệu đã cache   P2 -- Nâng cao

F5.2     Tìm kiếm cây theo tên           Room FTS query                                 P2 -- Nâng cao
--------------------------------------------------------------------------------------------------------

**F6 --- Thống kê & Gamification**
 
----------------------------------------------------------------------------------------------------
**Mã**   **Tính năng**                               **Ghi chú kỹ thuật**            **Giai đoạn**
  -------- ------------------------------------------- ------------------------------- ---------------
F6.1     Thống kê: số cây đã scan, streak chăm sóc   Dashboard widget                Bonus

F6.2     Huy hiệu thành tích (badges)                Unlock conditions               Bonus
----------------------------------------------------------------------------------------------------

**6. Danh sách màn hình (9 screens)**
 
-----------------------------------------------------------------------------------------------------
**\#**   **Màn hình**             **Mô tả**                                          **Phase**
  -------- ------------------------ -------------------------------------------------- ----------------
1        Splash Screen            Logo + loading animation                           P1 -- MVP

2        Onboarding               3 bước giới thiệu app, chọn mục tiêu               P2 -- Nâng cao

3        Home (Dashboard)         Quick scan CTA, cây đang chăm sóc, thống kê mini   P1 -- MVP

4        Camera / Scan            CameraX viewfinder, chụp hoặc chọn ảnh             P1 -- MVP

5        Kết quả nhận dạng        Loài + bệnh + % tin cậy + trạng thái mạng          P1 -- MVP

6        Chi tiết cây             Ảnh, mô tả, hướng dẫn chăm sóc, bệnh thường gặp    P1 -- MVP

7        Vườn của tôi             Danh sách cây đang chăm, nhật ký, nhắc nhở         P1 -- MVP

8        Lịch sử scan             Danh sách các lần scan trước đó                    P1 -- MVP

9        Danh mục cây (Catalog)   Browse + search + filter dữ liệu đã cache          P2 -- Nâng cao
-----------------------------------------------------------------------------------------------------

**6.1. Màn Kết quả nhận dạng --- ba trạng thái phải thiết kế**

Đây là màn duy nhất thay đổi đáng kể so với phiên bản 2, do kết quả đến từ hai nguồn độc lập và có thể một nguồn thất bại.
 
-------------------------------------------------------------------------------------------------------------------------------------------------
**Trạng thái**         **Hiển thị**
  ---------------------- --------------------------------------------------------------------------------------------------------------------------
Đang xử lý             Ảnh đã chụp + skeleton loading cho card loài; kết quả bệnh hiện trước vì chạy cục bộ, nhanh hơn

Thành công             Card loài (tên thường + tên khoa học + % tin cậy + top-3 khác) và card bệnh (tên bệnh + % + nút Xem cách xử lý)

Lỗi mạng / hết quota   Card bệnh hiển thị bình thường; chỗ card loài là banner \"Không nhận dạng được loài --- kiểm tra kết nối\" + nút Thử lại
-------------------------------------------------------------------------------------------------------------------------------------------------

Các màn còn lại giữ nguyên wireframe đã mô tả ở phiên bản 2 (mục 6.1--6.9).

**7. Thiết kế cơ sở dữ liệu (mức bảng)**

Sáu bảng, chia hai nhóm theo nguồn dữ liệu. Chi tiết từng cột được đặc tả ở tài liệu thiết kế CSDL riêng.
 
---------------------------------------------------------------------------------------
**Bảng**       **Nhóm**    **Nguồn dữ liệu**                  **Tính năng liên quan**
  -------------- ----------- ---------------------------------- -------------------------
plants         Cache       Ghi khi Pl@ntNet trả về loài mới   F2.1, F5.1, F5.2

plant_care     Tĩnh        JSON preload tự soạn \~30 cây      F2.2

diseases       Tĩnh        JSON preload theo 38 lớp mô hình   F1.3, F2.3

my_plants      Động        Người dùng tạo                     F3.1, F3.3

care_logs      Động        Người dùng tạo                     F3.2, F3.4

scan_history   Động        App ghi tự động mỗi lần scan       F4.1
---------------------------------------------------------------------------------------

Khác biệt chính so với phiên bản 2: bảng plants không còn là dữ liệu nạp sẵn mà trở thành cache tăng dần theo quá trình sử dụng, có khoá đối chiếu là tên khoa học và định danh GBIF do Pl@ntNet trả về. Phần hướng dẫn chăm sóc tách thành bảng riêng vì API không cung cấp dữ liệu này.

*Cấu hình bắt buộc: ksp { arg(\"room.schemaLocation\", \"\$projectDir/schemas\") } đặt ở cấp cao nhất của app/build.gradle.kts (ngoài khối android) để Room xuất schema JSON phục vụ migration.*

**8. Timeline triển khai**

So với phiên bản 2, hai tuần dành cho thu thập dữ liệu và huấn luyện mô hình được giải phóng, phân bổ lại cho tích hợp API, xử lý trạng thái offline và hoàn thiện giao diện.
 
------------------------------------------------------------------------------------------------------------------------
**Giai đoạn**         **Thời gian**   **Nội dung chính**
  --------------------- --------------- ----------------------------------------------------------------------------------
Setup                 Đã xong 01/10   Khởi tạo project, cấu hình Gradle, Git, repo GitHub

P1 --- MVP (phần 1)   Tuần 1          Package structure, Hilt, Theme, Navigation 9 route, thiết kế và dựng Room schema

P1 --- MVP (phần 2)   Tuần 2          CameraX, tích hợp Pl@ntNet API, tích hợp TFLite, màn Kết quả + xử lý offline

P1 --- MVP (phần 3)   Tuần 3          Chi tiết cây, Vườn của tôi, nhật ký, nhắc nhở, lịch sử scan

P2 --- Nâng cao       Tuần 4--5       Onboarding, Catalog + search, timeline chăm sóc, bộ sưu tập, hiển thị quota

Bonus                 Tuần 6          Thống kê dashboard, huy hiệu, polish UI/UX

Final                 Tuần cuối       Test toàn bộ, fix bug, viết báo cáo, chuẩn bị bảo vệ
------------------------------------------------------------------------------------------------------------------------

**9. Phân chia công việc**

Ranh giới hợp đồng giữa hai người là các interface trong domain/model và domain/repository. Hai bên thống nhất các interface này trước khi tách ra làm độc lập; bên nào cần bên kia thì dùng fake implementation tạm.
 
------------------------------------------------------------------------------------------------------------------------------------
**Tuần**   **Người A --- Nhận dạng & Scan**                                    **Người B --- Dữ liệu & Vườn**
  ---------- ------------------------------------------------------------------- -----------------------------------------------------
1          Chốt interface domain, dựng data/remote cho Pl@ntNet, lấy API key   Package structure, Hilt, Theme, Navigation skeleton

2          CameraX, tiền xử lý ảnh, TFLite classifier, màn Scan                Room entity/DAO/DB, soạn JSON preload, Repository

3          Màn Kết quả, xử lý offline và lỗi API                               Màn Home, Vườn của tôi, nhật ký, nhắc nhở

4--5       Màn Chi tiết cây, Lịch sử scan, hiển thị quota                      Catalog + search, Onboarding, bộ sưu tập

6+         Polish, test luồng scan                                             Thống kê, huy hiệu, test luồng dữ liệu
------------------------------------------------------------------------------------------------------------------------------------

**10. Rủi ro & phương án dự phòng**
 
----------------------------------------------------------------------------------------------------------------------------------------------------------------
**Rủi ro**                           **Mức độ**   **Phương án xử lý**
  ------------------------------------ ------------ --------------------------------------------------------------------------------------------------------------
Mất mạng khi demo bảo vệ             Cao          Chuẩn bị sẵn vài kết quả đã cache trong Room; demo chẩn đoán bệnh (chạy offline) trước, nhận dạng loài sau

Hết quota 500 lượt/ngày              Thấp         Hiển thị quota còn lại (F1.6); dùng tài khoản dự phòng của thành viên thứ hai

API key lộ trên GitHub               Trung bình   Đặt trong local.properties, kiểm tra .gitignore trước lần push đầu; nếu lỡ lộ thì thu hồi và tạo key mới

Mô hình TFLite tải về không chạy     Trung bình   Kiểm tra noCompress \"tflite\"; thử mô hình thay thế từ nguồn khác; dự phòng cuối là tự fine-tune trên Colab

Pl@ntNet đổi chính sách / API        Thấp         Kindwise (plant.id) làm phương án thay thế, 100 credit miễn phí khi đăng ký

Ảnh chụp kém làm độ chính xác thấp   Trung bình   Overlay hướng dẫn khung hình; cho phép gửi nhiều ảnh (F1.7)
----------------------------------------------------------------------------------------------------------------------------------------------------------------

**11. Ứng dụng tham khảo trên thị trường**
 
-------------------------------------------------------------------------------------------------------------
**Ứng dụng**         **Nổi bật**                             **Học được gì**
  -------------------- --------------------------------------- ------------------------------------------------
PictureThis          UX mượt, scan nhanh, DB lớn             Flow scan → result → detail rất tốt

PlantNet             Chính là engine LeafLens đang dùng      Cách hiển thị kết quả nhiều loài kèm % tin cậy

Seek (iNaturalist)   Gamification tốt, nhận dạng real-time   Huy hiệu + streak giữ người dùng

Flora Incognita      Chính xác cao, giao diện đơn giản       UI tối giản nhưng đầy đủ thông tin
-------------------------------------------------------------------------------------------------------------

*Ghi chú: phần lớn ứng dụng thương mại trong bảng này cũng dùng kiến trúc remote inference cho nhận dạng loài, vì không gian nhãn quá lớn để chạy on-device. Lựa chọn kiến trúc lai của LeafLens vì vậy phù hợp với thực tiễn ngành.*
