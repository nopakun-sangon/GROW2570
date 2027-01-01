# Changelog — GROW 2570 (Personal Life OS)

บันทึกประวัติการพัฒนา ฟีเจอร์ใหม่ และการปรับปรุงสถาปัตยกรรมของแต่ละเวอร์ชัน

---

## [v1.0.0] - 2027-01-01 (Initial Release)

### ✨ ฟีเจอร์หลัก (Core Modules)
- **Today Dashboard:** แถบสรุปสุขภาพ & งบรายวัน, พรีวิวปฏิทินเครื่อง, เช็กอินเป้าหมาย 4 Tags (`#DevOps`, `#English`, `#Communication`, `#Workout`) 3 สถานะ (`Done`, `Minimum`, `Skip`) พร้อมโน้ต, Weekly Review และปุ่มลัด FAB (`+`)
- **Workout Tracker:** คลังท่าออกกำลังกาย (`kg × reps` และ `เวลา/ระยะทาง`), ตารางฝึกสำเร็จรูป (1-Tap Routines), แสดงสถิติ `Previous`, ตรวจจับ `🏆 PR`, และตัวจับเวลาพักเซ็ตแบบ `Epoch Timestamp` (แม่นยำแม้ปิดจอ)
- **Calendar Sync:** ซิงก์อ่าน/เขียนนัดหมายกับ Android Calendar Provider (`READ_CALENDAR` / `WRITE_CALENDAR`) โดยไม่ต้องใช้ OAuth พร้อมจุดสีแยกหมวดหมู่
- **Expense Tracker:** ระบบจดรายรับ-รายจ่ายด่วน, แยกงบผันแปรรายวันออกจากบิลรายเดือน, จัดการ Recurring Bills และส่งออกไฟล์ `.csv` (UTF-8 BOM)
- **Stats & Summary:** คำนวณ Streak แยกตาม `#Tag` (นับรวม `Done` + `Minimum`), GitHub-style Contribution Heatmap, เป้าหมายรายไตรมาส `Q1–Q4/2570` และกราฟ Workout Volume

### 🛠️ สถาปัตยกรรม & ความเสถียร (Architecture & Reliability)
- แยกโครงสร้างฐานข้อมูล `GoalTaskTemplateEntity` ออกจาก `DailyTaskLogEntity` เพื่อให้กิจวัตรประจำวันแสดงผลอัตโนมัติทุกเช้าและคำนวณ Heatmap ย้อนหลังได้ครบ 365 วัน
- รองรับ Android 14+ Health Connect Privacy Rationale (`VIEW_PERMISSION_USAGE` `activity-alias`) และมีโหมดบันทึกสุขภาพด้วยตัวเอง (Manual Fallback) สำหรับอุปกรณ์หรือ Emulator ที่ไม่มี Health Connect
- เพิ่มระบบสำรองและกู้คืนข้อมูลทั้งหมดด้วยไฟล์ `.json` (Full Offline Backup/Restore) และ `EveningReminderWorker` แจ้งเตือนเบาๆ เวลา 21:00
- ตั้งค่า GitHub Actions CI/CD (`Gradle 8.10.2` + `JDK 17` + `Kotlin 2.0.21` + `KSP`) สร้าง APK และเผยแพร่ขึ้น GitHub Release อัตโนมัติ

