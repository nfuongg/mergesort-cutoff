# Thí nghiệm CUTOFF cho Mergesort

---

## 1. Mục tiêu

Slide 2.2 "Mergesort: practical improvements" đề xuất chuyển sang Insertion sort cho mảng con nhỏ: khi đoạn còn lại có không quá CUTOFF phần tử thì gọi `Insertion.sort(a, lo, hi)` thay vì đệ quy tiếp. Giáo trình nhắc hai giá trị: 7 (Java 6 system sort) và 10. Ngoài ra slide minh họa dùng cutoff = 12.

Câu hỏi:
1. Trên máy của em và với cài đặt mergesort em dựng từ slide, CUTOFF nào là tốt nhất?
2. Cải tiến này tiết kiệm được bao nhiêu thời gian so với mergesort thuần (CUTOFF = 1)?
3. Giữa 7 và 10, giá trị nào tốt hơn?

## 2. Phương pháp

Áp dụng khung: observe → hypothesize → predict → verify → validate.

- **Observe:** đo thời gian `Merge.sort(a)` và đếm số phép so sánh với nhiều CUTOFF, nhiều N, nhiều phân bố.
- **Hypothesize:** T(N) ~ a · N lg N, với hệ số a phụ thuộc CUTOFF. Dự đoán đường T theo CUTOFF có dạng chữ U:
  - CUTOFF = 1 chịu toàn bộ overhead đệ quy và merge ở các tầng thấp;
  - CUTOFF rất lớn thì insertion sort, tốn ~k²/4 phép so sánh cho mảng cỡ k, chiếm ưu thế.
- **Predict/Verify:** so sánh tỉ số T(2N)/T(N) với dự đoán của N lg N, ước lượng số mũ b trong T = a·N^b.
- **Validate:** lặp lại trên 5 phân bố × 2 kiểu phần tử, và so sánh với một lần đo độc lập trước đó (mục 4.6).

### 2.1. Cài đặt

Các file thuật toán được viết lại từ slide, ngoài tham số CUTOFF không có tối ưu nào khác (không có "stop if already sorted", không có kỹ thuật bỏ copy sang `aux`):

- `Insertion.java` / `InsertionInt.java`: theo slide, mở rộng cho dải `[lo, hi]`.
- `Merge.java` / `MergeInt.java`: `merge` theo slide, `sort` theo tr.18:
  ```java
  if (hi <= lo + CUTOFF - 1) { Insertion.sort(a, lo, hi); return; }
  ```
  Điều kiện này tương đương `hi - lo + 1 <= CUTOFF`, tức mảng con có tối đa CUTOFF phần tử sẽ được giao cho insertion sort. Với CUTOFF = 1 ta có mergesort thuần: mảng 1 phần tử vẫn gọi insertion, nhưng vòng lặp không làm gì.
- Mảng `aux` được cấp phát **một lần** trong `sort(Comparable[] a)`, nên chi phí cấp phát không phụ thuộc CUTOFF.

Bộ đếm `compares` được thêm vào Merge/Insertion để đo cost model. Vì `count` là biến `public static` không `final`, mỗi lời gọi `less()` vẫn phải đọc `count` và rẽ nhánh. Nhánh này luôn sai nên branch predictor đoán đúng, chi phí còn lại là một lệnh load và một lệnh so sánh. Em **chưa đo riêng** overhead này so với bản không có bộ đếm (xem Hạn chế). Overhead này như nhau với mọi CUTOFF ở cùng số lần gọi `less()`, nên ảnh hưởng chủ yếu tới thời gian tuyệt đối, ít ảnh hưởng tới việc so sánh giữa các CUTOFF.

Khung đo (`Harness.java`), sinh dữ liệu (`DataGen.java`), kiểm tra (`Verify.java`) và script phân tích có AI hỗ trợ.

Kiểm tra tính đúng đắn:
1. Trong Harness, sau mỗi lần sort: `Verify.checkSorted(a)` và so sánh tổng phần tử trước và sau khi sort (`sumCheck`). Kiểm tra tổng là kiểm tra yếu: nó không phát hiện được trường hợp một phần tử bị mất và một phần tử khác bị nhân đôi mà tổng không đổi.
2. Trong `analyze.py`: `Arrays.hashCode` của mảng đã sắp phải giống nhau qua mọi CUTOFF ở cùng (type, N, dist, rep). Vì mọi CUTOFF sắp cùng một input, kết quả đúng phải là cùng một mảng. Kiểm tra này đã pass trên toàn bộ `full_*.csv`.

### 2.2. Thiết kế thí nghiệm

| Biến | Giá trị |
|---|---|
| CUTOFF | 1–16, 18, 20, 24, 32, 48, 64 (22 giá trị) |
| N | 50k, 100k, 200k, 400k, 500k, 800k, 1M, 2M (8 giá trị) |
| Cặp N gấp đôi | 50k↔100k, 100k↔200k, 200k↔400k, 400k↔800k, 500k↔1M, 1M↔2M |
| Phân bố | random, sorted, reverse, nearly-sorted (N/100 lần đổi chỗ ngẫu nhiên), duplicates (√N giá trị phân biệt) |
| Kiểu | `Comparable[]` (Integer boxed), `int[]` |
| Timing | 30 lần/cấu hình |
| Counting | 1 lần/cấu hình (đếm là tất định), N = 100k, 500k, 1M |
| Warmup | 5 vòng JIT trước khi đo |

Tổng cộng 2 × 26.400 = 52.800 dòng timing và 660 dòng counting.

### 2.3. Quy ước đo để giảm nhiễu

- Trước khi đo: cắm sạc, bật power plan High performance, tắt các ứng dụng đang chạy, rồi chạy `sysinfo.ps1` để ghi lại trạng thái máy ngay trước lần đo. Các script được chạy trực tiếp từ cmd, và em không dùng máy trong suốt khoảng 90 phút đo.
- Ghim JVM vào các luồng logic 0–7 (`start /affinity FF`). Trên i5-13420H đây là 4 P-core (mỗi core 2 luồng), tránh để JVM chạy trên E-core chậm hơn.
- Cố định heap `-Xms2g -Xmx2g`.
- Warmup JIT trước khi đo.
- Xáo trộn thứ tự chạy các cấu hình (seed cố định) để nhiệt độ/turbo của CPU không thiên vị cho một CUTOFF nào.
- Ở mỗi rep, mọi CUTOFF sắp xếp cùng một mảng input (cùng seed), nên các CUTOFF được so sánh trên cùng dữ liệu.
- Sinh dữ liệu và clone mảng nằm ngoài vùng đo thời gian.
- Báo cáo trung vị của 30 lần đo kèm khoảng tin cậy 95% (bootstrap) của trung vị. Dùng trung vị vì một số cấu hình có outlier lớn. Ví dụ Comparable 50k nearly C=24 có mean 12,3 ms trong khi median chỉ 3,1 ms, nhiều khả năng do GC hoặc JIT chen vào một vài lần đo.

## 3. Cấu hình máy

| | |
|---|---|
| Laptop | ASUS Vivobook 16X K3605VC |
| CPU | Intel Core i5-13420H (4 P-core + 4 E-core, 12 luồng, base 2,1 GHz) |
| Cache | L2 7 MB (tổng), L3 12 MB |
| RAM | 16 GB |
| OS | Windows 11 Home build 26200 |
| Java | Oracle JDK 25.0.2 LTS, HotSpot 64-Bit Server VM |

Trạng thái máy lúc đo :`results/sysinfo.txt`

## 4. Kết quả

Mọi bảng và đồ thị đều tái lập được bằng `python scripts/analyze.py` từ dữ liệu thô trong `results/raw/`.

![Tốc độ tương đối T/T(CUTOFF=1) theo CUTOFF](../results/plots/headline.png)

*Hình 1. Thời gian chuẩn hóa theo mergesort thuần (CUTOFF = 1), trục CUTOFF dạng log. Đường đứt nét đánh dấu CUTOFF = 7 và 10.*

### 4.1. Dữ liệu ngẫu nhiên

Thời gian trung vị (ms):

| Type | N | C=1 | C=7 | C=10 | Best C | Best (ms) | Gain C=7 | Gain C=10 | Gain best |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Comparable | 100k | 16,07 | 14,79 | 14,67 | 14 | 14,37 | 8,0% | 8,7% | 10,6% |
| Comparable | 200k | 51,15 | 47,04 | 47,24 | 7 | 47,04 | 8,0% | 7,6% | 8,0% |
| Comparable | 400k | 111,74 | 103,92 | 104,02 | 6 | 103,27 | 7,0% | 6,9% | 7,6% |
| Comparable | 500k | 142,48 | 134,47 | 133,19 | 12 | 133,02 | 5,6% | 6,5% | 6,6% |
| Comparable | 800k | 245,37 | 231,49 | 232,63 | 11 | 230,14 | 5,7% | 5,2% | 6,2% |
| Comparable | 1M | 319,47 | 302,24 | 300,08 | 9 | 299,22 | 5,4% | 6,1% | 6,3% |
| Comparable | 2M | 720,39 | 686,65 | 682,59 | 9 | 680,92 | 4,7% | 5,3% | 5,5% |
| int | 100k | 7,80 | 6,75 | 6,73 | 32 | 6,30 | 13,5% | 13,7% | 19,2% |
| int | 200k | 16,60 | 14,67 | 14,62 | 14 | 13,73 | 11,6% | 12,0% | 17,3% |
| int | 400k | 34,89 | 30,55 | 30,48 | 32 | 28,75 | 12,5% | 12,6% | 17,6% |
| int | 500k | 44,63 | 39,90 | 38,31 | 32 | 36,90 | 10,6% | 14,2% | 17,3% |
| int | 800k | 73,35 | 65,61 | 65,42 | 13 | 61,92 | 10,6% | 10,8% | 15,6% |
| int | 1M | 93,61 | 83,82 | 82,37 | 20 | 78,03 | 10,5% | 12,0% | 16,7% |
| int | 2M | 196,71 | 177,69 | 171,29 | 48 | 165,11 | 9,7% | 12,9% | 16,1% |

"Vùng tương đương" là tập các CUTOFF có CI95 của trung vị chồng lên CI95 của CUTOFF tốt nhất. Đây là tiêu chí thô (không phải kiểm định thống kê), dùng để biết những CUTOFF nào không phân biệt được với giá trị tốt nhất:

| Type | N | Best | Vùng tương đương |
|---|---:|---:|---|
| Comparable | 200k | 7 | 6–12 |
| Comparable | 400k | 6 | 6–11 |
| Comparable | 500k | 12 | 5, 7–14 |
| Comparable | 800k | 11 | 6–11, 14, 15, 16, 20 |
| Comparable | 1M | 9 | 4, 5, 7–14 |
| Comparable | 2M | 9 | 4–14 |
| int | 200k | 14 | 13–16, 18, 20, 24, 32 |
| int | 400k | 32 | 32 |
| int | 500k | 32 | 32, 48 |
| int | 800k | 13 | 13–16, 18, 20, 24 |
| int | 1M | 20 | 16, 18, 20, 24 |
| int | 2M | 48 | 32, 48 |

Nhận xét:

- **Comparable[]:** với N ≥ 200k, CUTOFF tốt nhất luôn nằm trong khoảng 6–12, và vùng tương đương ở mọi N đều chứa từ 7 đến 11. Như vậy cả 7 và 10 đều không phân biệt được với giá trị tốt nhất ở mọi N ≥ 200k. Mọi CUTOFF trong khoảng 7–14 chậm hơn best không quá ~2,5%. Một số vùng bị "thủng" (ví dụ 1M thiếu 6, 800k thiếu 12, 13 nhưng lại có 14–16, 20), cho thấy tiêu chí chồng CI có bắt cả nhiễu. Ở N = 100k, best là 14 và vùng tương đương dịch lên 13–20; N nhỏ nên nhiễu tương đối lớn hơn.
- **int[]:** vùng tối ưu nằm cao hơn rõ rệt. Từ CUTOFF ≈ 13 đến 48, đường cong gần như phẳng (Hình 1, góc trên phải). Best CUTOFF nhảy qua lại 14 → 32 → 32 → 13 → 20 → 48 khi N tăng, không có xu hướng tăng dần. Với int, mọi CUTOFF trong khoảng 16–48 đều nhanh hơn C=10 khoảng 1–6% tùy N. Mục 4.5 phân tích kỹ hơn vì sao best nhảy như vậy.
- **Mức tiết kiệm so với mergesort thuần (random):** với Comparable, C=7/10 tiết kiệm 5–9% và best tiết kiệm 5,5–10,6%; với int, C=7/10 tiết kiệm 10–14% và best tiết kiệm 16–19%.

### 4.2. Các phân bố khác

| Dist | Best (Comparable 1M) | Vùng tương đương | Best (int 1M) | Vùng tương đương |
|---|---:|---|---:|---|
| random | 9 | 4, 5, 7–14 | 20 | 16–24 |
| sorted | 64 | 64 | 64 | 64 |
| nearly | 64 | 64 | 64 | 64 |
| reverse | 4 | 4–6 | 12 | 8–16, 18, 20, 24 |
| duplicates | 14 | 4–14 | 24 | 16–24 |

- **sorted/nearly:** CUTOFF càng lớn càng nhanh, vì insertion sort trên mảng đã sắp chỉ cần k − 1 phép so sánh cho mảng cỡ k, trong khi merge vẫn copy toàn bộ sang `aux`. Ở CUTOFF = 64, Comparable nhanh hơn mergesort thuần 25–37%, int nhanh hơn 37–51%. CUTOFF tốt nhất vượt ra ngoài dải em đo (64 là giá trị lớn nhất đã thử).
- **reverse:** đây là trường hợp xấu nhất của insertion sort (~k²/2 phép so sánh), nên CUTOFF tối ưu của Comparable thấp hơn hẳn.

**So sánh C=7 và C=10 trên reverse Comparable:**

| N | T(C=7) ms | T(C=10) ms | Chênh lệch | Compares C=7 / C=10 (N=1M) |
|---:|---:|---:|---:|---|
| 500k | 106,39 | 110,05 | +3,4% | |
| 800k | 179,12 | 178,77 | −0,2% | |
| 1M | 225,28 | 231,89 | +2,9% | 10,80M / 11,79M (+9%) |
| 2M | 475,78 | 488,33 | +2,6% | |

C=10 chậm hơn C=7 khoảng 3% ở 500k, 1M, 2M, nhưng **bằng nhau ở 800k**. Phân tích lượng tử hóa ở mục 4.5 giải thích được điều này: với N = 800k, cây đệ quy khi dùng C=7 và C=10 giống hệt nhau. Vậy câu "C=10 luôn tốt hơn C=7" không đúng với dữ liệu reverse. Tuy vậy, vùng tối ưu cho reverse ở 1M là {4..6}, nên cả 7 và 10 đều nằm ngoài vùng này.

### 4.3. Doubling hypothesis và power law

Tỉ số T(2N)/T(N) với CUTOFF = 10, dữ liệu random. Giá trị kỳ vọng tính theo N lg N: 2·lg(2N)/lg N.

| Type | N₁ → N₂ | T₂/T₁ | Kỳ vọng |
|---|---:|---:|---:|
| int | 50k → 100k | 2,11 | 2,13 |
| int | 100k → 200k | 2,17 | 2,12 |
| int | 200k → 400k | 2,09 | 2,11 |
| int | 400k → 800k | 2,15 | 2,11 |
| int | 500k → 1M | 2,15 | 2,11 |
| int | 1M → 2M | 2,08 | 2,10 |
| Comparable | 50k → 100k | 2,17 | 2,13 |
| Comparable | 100k → 200k | **3,22** | 2,12 |
| Comparable | 200k → 400k | 2,20 | 2,11 |
| Comparable | 400k → 800k | 2,24 | 2,11 |
| Comparable | 500k → 1M | 2,25 | 2,11 |
| Comparable | 1M → 2M | 2,27 | 2,10 |

Với `int[]`, tỉ số dao động quanh giá trị kỳ vọng của N lg N, sai lệch không quá ~2,5%. Với `Comparable[]`, có một bước nhảy bất thường ở 100k → 200k, xuất hiện ở mọi phân bố: random 3,22; duplicates 3,47; nearly 4,58; reverse 5,17; sorted 5,16. Ở các cặp còn lại, tỉ số vẫn cao hơn kỳ vọng 4–8%.

Fit T = a · N^b bằng hồi quy tuyến tính trên log-log, CUTOFF = 10 (`power_law.csv`, `power_law_restricted.csv`):

| Type | Dist | b (toàn dải 50k–2M) | b (N ≥ 200k) |
|---|---|---:|---:|
| int | random | 1,08 | 1,07 |
| int | sorted | 1,08 | 1,08 |
| int | reverse | 1,08 | 1,08 |
| int | nearly | 1,10 | 1,07 |
| int | duplicates | 1,06 | 1,06 |
| Comparable | random | 1,26 | 1,16 |
| Comparable | sorted | 1,37 | 1,08 |
| Comparable | reverse | 1,37 | 1,08 |
| Comparable | nearly | 1,33 | 1,09 |
| Comparable | duplicates | 1,27 | 1,15 |

Với N lg N, số mũ cục bộ là 1 + 1/ln N ≈ 1,07–1,08 trong dải này. `int[]` khớp lý thuyết. `Comparable[]` lệch nhiều khi tính cả 50k–100k. Khi bỏ hai mốc đó, các phân bố có cấu trúc (sorted, reverse, nearly) về khoảng 1,08–1,09, nhưng random và duplicates vẫn ở mức 1,15–1,16.

**Giả thuyết (chưa kiểm chứng).** `int[]` không có hiện tượng này, nên nguyên nhân nằm ở việc dùng object `Integer`. Em có hai giả thuyết:

1. **Cache:** `Comparable[]` là mảng tham chiếu tới các object `Integer` (khoảng 16 byte mỗi object) nằm rải rác trên heap, nên mỗi phép so sánh phải đi theo con trỏ. Tổng dữ liệu (object + `a` + `aux`) khoảng 2,4 MB ở 100k và 4,8 MB ở 200k, tức đã lớn hơn L2 của một P-core từ trước, và tiến dần tới L3 12 MB khi N tăng. Tỉ lệ cache miss tăng thì thời gian tăng nhanh hơn N lg N. Random và duplicates bị ảnh hưởng mạnh nhất, phù hợp với việc thứ tự truy cập object ở các phân bố này ngẫu nhiên hơn. Tuy nhiên các ngưỡng dung lượng cache không khớp chính xác với bước nhảy 100k → 200k, nên giả thuyết này chưa đủ.
2. **GC:** mỗi lần chạy, `DataGen` tạo N object `Integer` mới. GC có thể chen vào vùng đo thời gian, và tần suất GC phụ thuộc N.

Bước nhảy 100k → 200k xuất hiện gần như y hệt ở cả hai lần đo (3,21 và 3,22, mục 4.6), nên đây là hiện tượng có hệ thống chứ không phải do ứng dụng nền. Để phân biệt hai giả thuyết, cần chạy lại với `-Xlog:gc` (xem GC có xảy ra trong lúc sort không) và đo thêm nhiều mốc N giữa 100k và 400k (xem bước nhảy là đột ngột hay tăng dần). Em chưa làm hai việc này.

### 4.4. Cost model: số phép so sánh

Số phép so sánh (tất định, 1 lần chạy), random N = 1M. Comparable và int cho số liệu giống hệt nhau vì cùng thuật toán:

| CUTOFF | compares | / (N lg N) |
|---:|---:|---:|
| 1 | 18.674.892 | 0,937 |
| 3 | 18.674.854 | 0,937 |
| 7 | 18.822.569 | 0,944 |
| 10 | 19.073.077 | 0,957 |
| 16 | 20.225.581 | 1,015 |
| 32 | 23.186.972 | 1,163 |
| 64 | 29.901.732 | 1,500 |

![Số phép so sánh theo CUTOFF](../results/plots/compares_vs_cutoff__int__random.png)

*Hình 2. Số phép so sánh theo CUTOFF, int[] random.*

Số phép so sánh chỉ giải thích được **vế phải** của chữ U:

- Khi CUTOFF tăng, số phép so sánh tăng (0,94 → 1,50 × N lg N). Insertion sort trên mảng ngẫu nhiên cỡ k tốn ~k²/4 phép so sánh, nhiều hơn merge cho cùng mảng con. Đây là lý do CUTOFF ≥ ~24 (Comparable) hoặc ≥ 64 (int) bắt đầu chậm lại.
- Nhưng CUTOFF nhỏ nhất lại có ít phép so sánh nhất. Nếu chỉ dùng cost model này thì CUTOFF = 1 là tối ưu, trái với thời gian đo được.
- `int[]` và `Comparable[]` có cùng số phép so sánh nhưng CUTOFF tối ưu khác nhau, nên số phép so sánh không phải là chi phí duy nhất.

**Vế trái của chữ U cần cost model truy cập mảng (array accesses), cost model mà slide 1.4 dùng và slide 2.2 dùng cho mệnh đề "mergesort dùng ≤ 6N lg N array accesses".** Ước lượng (em chưa đo bằng bộ đếm):

- Mỗi tầng merge copy toàn bộ đoạn sang `aux` (2 truy cập mỗi phần tử: đọc `a`, ghi `aux`), rồi ghi trả về `a` (thêm 2 truy cập mỗi phần tử). Tức là khoảng 4N truy cập mỗi tầng, chưa kể truy cập để so sánh.
- Với N = 1M, cây có khoảng lg N ≈ 20 tầng. CUTOFF 8–14 dừng ở mảng lá cỡ 7–8, bỏ được 3 tầng dưới cùng, tức tiết kiệm khoảng 12N truy cập copy. Đổi lại, insertion sort trên mảng cỡ ~8 tốn thêm vài phép so sánh và đổi chỗ.
- Thêm vào đó là chi phí lời gọi hàm: số lời gọi `sort`/`merge` giảm khoảng 2 lần với mỗi tầng bị cắt.

Vậy chi phí thực có hai thành phần ngược chiều nhau:
1. **Phép so sánh và đổi chỗ trong insertion sort**: tăng theo CUTOFF, gây ra vế phải và quyết định **cận trên** của vùng tối ưu.
2. **Copy qua `aux` ở các tầng merge thấp và overhead lời gọi đệ quy**: giảm khi CUTOFF tăng, gây ra vế trái và quyết định **cận dưới** của vùng tối ưu.

Với `int`, phép so sánh và đổi chỗ rẻ (giá trị nằm liền nhau trong mảng), nên thành phần 1 tăng chậm và điểm cân bằng dịch lên cao. Điều này phù hợp với vùng tối ưu 16–48 của int.

Trên dữ liệu sorted, số phép so sánh **giảm** khi CUTOFF tăng (10,07M ở C=1 xuống 7,99M ở C=64), vì insertion trên mảng đã sắp chỉ tốn k − 1 phép so sánh. Trên reverse thì ngược lại, tăng rất nhanh (9,88M ở C=1 lên 37,0M ở C=64). Điều này khớp với kết quả thời gian ở 4.2.

### 4.5. Lượng tử hóa CUTOFF theo cấu trúc cây đệ quy

Nhóm các CUTOFF có cùng số phép so sánh (`quantization.csv`, N = 1M, random):

| compares | Các CUTOFF |
|---:|---|
| 18.674.892 | 1, 2 |
| 18.674.854 | 3 |
| 18.728.384 | 4, 5, 6 |
| 18.822.569 | 7 |
| 19.073.077 | 8–14 |
| 19.889.337 | 15 |
| 20.225.581 | 16, 18, 20, 24 |
| 23.186.972 | 32, 48 |
| 29.901.732 | 64 |

Giải thích: `sort` chia đôi mảng, nên ở độ sâu k các mảng con có cỡ ⌊N/2^k⌋ hoặc ⌈N/2^k⌉. Với N = 10⁶:

| Độ sâu k | N/2^k | Cỡ mảng con |
|---:|---:|---|
| 14 | 61,0 | 61–62 |
| 15 | 30,5 | 30–31 |
| 16 | 15,3 | 15–16 |
| 17 | 7,6 | 7–8 |

Hai CUTOFF dừng đệ quy ở cùng các nút thì là **cùng một thuật toán** trên N đó. Ví dụ mọi CUTOFF từ 8 đến 14 đều dừng ở các mảng cỡ 7–8 (độ sâu 17). CUTOFF 15 chỉ dừng được một phần các nút cỡ 15–16, nên đứng riêng một nhóm. CUTOFF 16–29 dừng ở độ sâu 16, CUTOFF 31–60 dừng ở độ sâu 15 (CUTOFF 30 dừng được một phần nên lại là nhóm riêng). Bảng trên khớp với cách giải thích này. Ngoại lệ là CUTOFF 1 và 2: cây khác nhau nhưng cùng số phép so sánh, vì sắp mảng cỡ 2 bằng insertion hay bằng merge đều tốn đúng 1 phép so sánh.

Hệ quả:

1. **Chênh lệch thời gian giữa các CUTOFF trong cùng một nhóm là nhiễu đo.** Ví dụ với Comparable 1M, lần đo này cho best = 9, còn lần đo trước (mục 4.6) cho best = 12. Cả 9 và 12 đều thuộc nhóm 8–14, tức là cùng một thuật toán với 10. "Best" chỉ là giá trị ngẫu nhiên có trung vị thấp nhất trong nhóm.
2. **Kiểm tra chéo với reverse ở 800k** (mục 4.2): 800000/2^16 ≈ 12,2 và 800000/2^17 ≈ 6,1. Ở N này, cả C=7 lẫn C=10 đều chia mảng cỡ 12–13 rồi dừng ở mảng cỡ 6–7, tức hai cây giống hệt nhau. Thời gian đo được khớp với dự đoán: 179,12 so với 178,77 ms (lần đo trước: 183,83 so với 183,96 ms). Ở 500k, 1M, 2M, C=7 tách các mảng cỡ 8 thành mảng cỡ 4, còn C=10 thì không, nên hai thuật toán khác nhau và cho thời gian khác nhau.
3. **Với int, chênh lệch giữa nhóm 16–29 và nhóm 31–60 lặp lại được, nhưng mô hình cây đệ quy không giải thích được.** 500k, 1M và 2M chênh nhau đúng lũy thừa của 2, nên có cùng dãy cỡ mảng con (đều có tầng cỡ 30–31 và tầng cỡ 15–16) và cùng các nhóm CUTOFF. Nếu chỉ có cấu trúc cây quyết định thời gian, ba N này phải cho cùng một nhóm tốt nhất. Thực tế không như vậy, và kết quả giống nhau ở cả hai lần đo (thời gian tốt nhất trong mỗi nhóm, ms):

   | N | Nhóm 8–14 | Nhóm 16–29 | Nhóm 31–60 | Nhóm thắng (lần này / lần trước) |
   |---:|---:|---:|---:|---|
   | 500k | 38,18 | 37,64 | **36,90** | 31–60 / 31–60 |
   | 1M | 82,13 | **78,03** | 79,84 | 16–29 / 16–29 |
   | 2M | 171,16 | 168,49 | **165,11** | 31–60 / 31–60 |

   Chênh lệch giữa hai nhóm chỉ khoảng 2%, nhưng lặp lại ở hai lần đo độc lập, nên không phải nhiễu ngẫu nhiên. Nguyên nhân phải nằm ngoài mô hình đếm phép toán, có thể do bộ nhớ: `a` + `aux` của int chiếm khoảng 4 MB (500k), 8 MB (1M) và 16 MB (2M) so với L3 12 MB. Tuy nhiên kết quả không đơn điệu theo N, nên em chưa giải thích được. Về mặt thực tế, cả hai nhóm 16–29 và 31–60 đều tốt hơn nhóm 8–14 (chứa C=10), và chênh lệch giữa chúng nhỏ.
4. Vì mọi N em đo đều có dạng (1, 2, 4, 5, 8) × 10ᵏ, nhiều CUTOFF luôn rơi vào cùng nhóm. Muốn tách 8, 10, 12, 14 ra, cần thêm các mốc N có N/2^k nằm ở những vị trí khác (ví dụ 700k, 1,3M, 1,7M).

### 4.6. Độ lặp lại: so sánh với lần đo trước

Trước lần đo này, em đã chạy toàn bộ thí nghiệm một lần với cùng code, cùng seed và cùng script, nhưng lúc đó máy còn mở Chrome, VS Code, Teams, Zoom. So sánh 880 cấu hình (type × N × dist × CUTOFF) giữa hai lần đo:

| | Comparable | int |
|---|---:|---:|
| Thay đổi trung vị, trung bình | −3,6% | −1,6% |
| Thay đổi trung vị, khoảng | −7,9% đến −0,4% | −21,8% đến +4,7% |
| Độ lệch chuẩn tương đối (std/median), lần mới so với lần cũ | còn 0,89 lần | còn 0,76 lần |

Lần đo trên máy sạch nhanh hơn một chút và ít dao động hơn, nhất là với Comparable. Tuy vậy, các kết luận chính không thay đổi:
- Best CUTOFF của Comparable thay đổi giữa hai lần đo (1M: 12 → 9, 2M: 12 → 9, 500k: 8 → 12), nhưng luôn ở trong cùng nhóm lượng tử hóa hoặc trong vùng tương đương. Đây đúng là điều mục 4.5 dự đoán.
- Best của int cũng giữ nguyên nhóm ở 400k, 500k, 1M, 2M. Ngoại lệ là 800k (32 → 13): lần đo cũ có vùng tương đương rất rộng (13–64), nên 13 vốn đã nằm trong vùng đó.
- C=7 và C=10 trên reverse Comparable 800k vẫn bằng nhau, và ở 500k, 1M, 2M C=10 vẫn chậm hơn khoảng 3%.

## 5. Thảo luận

### Vì sao CUTOFF giúp tiết kiệm thời gian

Mergesort đệ quy xuống tận mảng 1 phần tử. Các tầng dưới cùng có rất nhiều lời gọi hàm, và mỗi tầng phải copy toàn bộ dữ liệu sang `aux` rồi ghi ngược lại. Insertion sort trên mảng nhỏ không cần đệ quy, không copy qua `aux`, và chỉ truy cập một vùng nhớ liền kề. CUTOFF cắt bỏ các tầng dưới cùng này, đến khi chi phí ~k² của insertion sort bắt đầu lớn hơn phần tiết kiệm được.

### Vì sao CUTOFF tối ưu của int[] cao hơn Comparable[]

Với int, so sánh và đổi chỗ thao tác trực tiếp trên giá trị liền kề trong mảng. Với Comparable, mỗi phép so sánh phải đọc hai object `Integer` qua con trỏ và gọi `compareTo`. JIT thường inline được `Integer.compareTo` ở đây vì call site chỉ gặp đúng một kiểu, nên chi phí chính nhiều khả năng là truy cập bộ nhớ gián tiếp chứ không phải bản thân lời gọi hàm. Phần insertion sort (chi phí tăng theo k²) đắt hơn với Comparable, nên điểm cân bằng thấp hơn. Em chưa đo trực tiếp tỉ lệ chi phí một phép so sánh giữa hai kiểu.

### CUTOFF 7 so với 10

- Với Comparable random, cả 7 và 10 đều nằm trong vùng tương đương ở mọi N ≥ 200k, chênh nhau dưới ~1%. Ở một số N (ví dụ 800k với reverse) chúng còn là cùng một thuật toán.
- Với Comparable reverse, 7 nhanh hơn 10 khoảng 3% ở những N mà hai cây khác nhau. Kết quả này lặp lại ở cả hai lần đo.
- Với int, 10 nhanh hơn hoặc bằng 7 (0–4%), nhưng cả hai đều thua vùng 16–48.
- Con số 7 của Java 6 đi kèm hai cải tiến khác là "stop if already sorted" và bỏ copy sang `aux`, và được chọn trên phần cứng/JVM khác. Cài đặt của em không có hai cải tiến đó, nên thí nghiệm này không so sánh 7 và 10 trong đúng bối cảnh của Java 6. Dữ liệu từ một máy cũng không đủ để kết luận việc đổi 7 → 10 là do phần cứng mới.

## 6. Hạn chế

1. Chỉ chạy trên một máy (i5-13420H, JDK 25 HotSpot). Vị trí tối ưu có thể khác trên CPU/JVM khác.
2. Không tắt Turbo Boost (base 2,1 GHz, boost tối đa 4,6 GHz) và không theo dõi nhiệt độ CPU. Các dịch vụ nền của Windows (Defender, Update…) vẫn chạy. Em giảm ảnh hưởng bằng 30 lần đo, xáo trộn thứ tự và dùng trung vị, nhưng không loại bỏ được hoàn toàn.
3. Mục "No heavy apps" của `sysinfo.ps1` chỉ kiểm tra một danh sách ứng dụng cố định. Các ứng dụng khác được tắt thủ công và không có bản ghi tự động.
4. Ghim `/affinity FF` nhưng chưa kiểm tra lại luồng nào thực sự chạy trên P-core.
5. Giả thuyết về anomaly 100k → 200k của Comparable (cache hay GC) chưa được kiểm chứng.
6. Chỉ đếm phép so sánh, chưa đếm array accesses. Phần giải thích vế trái của chữ U ở 4.4 mới là ước lượng lý thuyết.
7. "Vùng tương đương" dựa trên việc CI chồng nhau, không phải kiểm định thống kê. Thiết kế cặp (cùng input cho mọi CUTOFF) cho phép làm tốt hơn, ví dụ kiểm định Wilcoxon trên hiệu T(C) − T(best) theo từng rep.
8. Các mốc N đều có dạng (1, 2, 4, 5, 8) × 10ᵏ, nên không tách được các CUTOFF trong cùng một nhóm (mục 4.5). Chênh lệch lặp lại được giữa hai nhóm 16–29 và 31–60 của int chưa được giải thích.
9. Chưa đo overhead của nhánh `if (count)` so với bản không có bộ đếm.
10. Với sorted/nearly, CUTOFF tối ưu nằm ngoài dải đo (> 64).

## 7. Kết luận

Trên máy thí nghiệm (i5-13420H, JDK 25), với cài đặt mergesort theo slide:

- **Comparable[] (random): chọn CUTOFF ≈ 7–12, trong đó 10 là lựa chọn hợp lý.** Với N ≥ 200k, mọi giá trị trong khoảng 7–14 chậm hơn best không quá ~2,5%. So với mergesort thuần, CUTOFF tiết kiệm 5–10% thời gian.
- **int[] (random): chọn CUTOFF ≈ 16–32.** Cả khoảng 16–48 đều tốt, nhanh hơn C=10 khoảng 1–6%; chênh lệch giữa các giá trị trong khoảng này chỉ khoảng 2%. So với mergesort thuần, CUTOFF tiết kiệm 16–19%.
- **Dữ liệu có cấu trúc:** sorted/nearly hưởng lợi từ CUTOFF lớn (tiết kiệm 25–51% ở C=64). Reverse cần CUTOFF nhỏ (4–6 với Comparable).
- **7 hay 10:** không có giá trị nào luôn tốt hơn. Với Comparable hai giá trị gần như tương đương; với reverse 7 nhỉnh hơn khoảng 3%; với int 10 nhỉnh hơn nhưng cả hai đều thấp hơn vùng tối ưu.
- **Cost model:** số phép so sánh giải thích vế phải của chữ U. Vế trái đến từ chi phí copy qua `aux` và lời gọi đệ quy ở các tầng thấp, cần cost model truy cập mảng (slide 1.4).
- Do mergesort chia đôi, nhiều CUTOFF liền nhau là cùng một thuật toán với một N cho trước. Chênh lệch thời gian giữa chúng là nhiễu đo, nên cần đọc "best CUTOFF" theo nhóm chứ không theo từng giá trị riêng lẻ. Hai lần đo độc lập xác nhận điều này.

## 8. Phụ lục: cách chạy lại

Xem `README.md`. Tóm tắt:

```powershell
powercfg /setactive 8c5e7fda-e8bf-4a96-9a85-a6e23a8c635c
powershell -ExecutionPolicy Bypass -File scripts\build.ps1
powershell -ExecutionPolicy Bypass -File scripts\sysinfo.ps1
powershell -ExecutionPolicy Bypass -File scripts\run_full.ps1    # ~90 phut
powershell -ExecutionPolicy Bypass -File scripts\run_counts.ps1  # ~1 phut
pip install -r requirements.txt
python scripts\analyze.py
```

Dữ liệu tái lập được nhờ seed cố định (42). Raw CSV, summary CSV và đồ thị đều có trong repo.
