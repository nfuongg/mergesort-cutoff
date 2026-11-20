# Mergesort CUTOFF Experiment

Thí nghiệm xác định giá trị CUTOFF phù hợp cho cải tiến Mergesort + Insertion sort, dựa trên slide 2.2 Mergesort, 2.1 Elementary Sorts và 1.4 Analysis of Algorithms.

Giáo trình nhắc đến CUTOFF = 7 (Java 6) và 10 (bản mới). Thí nghiệm đo thời gian + đếm số phép so sánh với 22 giá trị CUTOFF × 8 kích thước N × 5 phân bố × 2 kiểu dữ liệu, tổng cộng 52,800 phép đo timing + 660 phép đếm, để tìm vùng CUTOFF tối ưu trên cấu hình máy thực tế.

Báo cáo đầy đủ: [report/report.md](report/report.md)

## Cấu hình thí nghiệm

- Ngôn ngữ: Java 25 thuần.
- Máy đo: ASUS Vivobook 16X K3605VC, Intel Core i5-13420H (4 P-core + 4 E-core), 16 GB RAM, Windows 11.
- Quy ước đo: ghim JVM vào 4 P-core qua `start /affinity FF`, heap cố định `-Xms2g -Xmx2g`, warmup JIT, xáo trộn thứ tự chạy, 30 rep/cấu hình, báo trung vị + bootstrap CI95.
- Biến khảo sát:
  - CUTOFF: 1, 2, 3, ..., 16, 18, 20, 24, 32, 48, 64 (22 giá trị)
  - N: 50k, 100k, 200k, 400k, 500k, 800k, 1M, 2M
  - Phân bố: random, sorted, reverse, nearly-sorted, duplicates
  - Kiểu: `Comparable[]` (Integer boxed), `int[]` primitive

## Cấu trúc thư mục

```
mergesort-cutoff/
├── README.md, LICENSE, .gitignore, requirements.txt
├── src/main/java/cutoff/
│   ├── Merge.java, Insertion.java              (Comparable[], viết từ slide)
│   ├── MergeInt.java, InsertionInt.java        (int[], viết từ slide)
│   ├── DataGen.java                            (sinh dữ liệu + main dump CSV)
│   ├── Verify.java                             (kiểm sắp xếp + hash + sumCheck yếu)
│   └── Harness.java                            (khung đo thời gian + counting)
├── scripts/
│   ├── sysinfo.ps1       (thu thập cấu hình + auto-check trạng thái đo)
│   ├── build.ps1         (biên dịch Java)
│   ├── run_smoke.ps1     (smoke test ~2 phút)
│   ├── run_pilot.ps1     (pilot ~3 phút, dải CUTOFF rộng)
│   ├── run_full.ps1      (full timing ~90 phút, ghim P-core)
│   ├── run_counts.ps1    (counting pass ~1 phút, deterministic)
│   └── analyze.py        (pandas + matplotlib, sinh bảng + plot)
├── results/
│   ├── sysinfo.txt
│   ├── raw/              (CSV thô: full_*.csv, count_*.csv — đã commit)
│   ├── summary/          (CSV tổng hợp: summary, best_cutoff, comparison, doubling, power_law, power_law_restricted, counts, quantization)
│   └── plots/            (PNG: headline, time_vs_cutoff, normalized_c{7,10}, loglog, compares_vs_cutoff)
└── report/report.md
```

## Cách chạy lại

```powershell
# 1. Chuẩn bị môi trường
powercfg /setactive 8c5e7fda-e8bf-4a96-9a85-a6e23a8c635c
pip install -r requirements.txt

# 2. Biên dịch
powershell -ExecutionPolicy Bypass -File scripts\build.ps1

# 3. Ghi cấu hình máy NGAY TRƯỚC khi đo (sysinfo auto-check trạng thái hiện tại)
powershell -ExecutionPolicy Bypass -File scripts\sysinfo.ps1

# 4. Chạy thí nghiệm (~90 phút timing + 1 phút counting)
powershell -ExecutionPolicy Bypass -File scripts\run_full.ps1
powershell -ExecutionPolicy Bypass -File scripts\run_counts.ps1

# 5. Phân tích + vẽ đồ thị
python scripts\analyze.py
```

Dữ liệu random tái lập được nhờ seed cố định (42). Nếu chỉ muốn xem lại các bảng/đồ thị mà không chạy lại thí nghiệm, bước 5 đọc trực tiếp từ `results/raw/*.csv` đã có sẵn trong repo.
