# 🌱 GROW 2570 — Personal Life OS (Android Offline-First)

แอปพลิเคชัน **Personal Life OS** แบบ **Offline-First 100%** สำหรับติดตามแผนพัฒนาตัวเองปี พ.ศ. 2570 (2027) พัฒนาด้วย **Kotlin + Jetpack Compose (Material Design 3) + Room SQLite + Android Health Connect SDK + Android Calendar Provider**

---

## ✨ ฟีเจอร์หลัก (5 แท็บครบวงจร)

1. **🏠 วันนี้ (Today Dashboard)**
   - **Health & Budget Strip:** สรุปก้าวเดิน (Circular Progress Ring), ชั่วโมงการนอน, ชีพจร, น้ำหนัก (ดึงอัตโนมัติจาก **Health Connect SDK** พร้อมโหมดบันทึกเองสำรอง) และงบรายวันผันแปร
   - **Calendar Preview:** ดึงนัดหมายวันนี้จาก **Google / Samsung Calendar** ในเครื่องผ่าน `CalendarContract` โดยไม่ต้องใช้ OAuth พร้อมแจ้งเตือนบิลที่ใกล้ครบกำหนด
   - **Daily Task & Tag Check-in:** แยกตาม `#DevOps`, `#English`, `#Communication`, `#Workout` เช็กอินได้ 3 สถานะ (`สำเร็จ Done`, `ขั้นต่ำ Minimum`, `ข้าม Skip`) พร้อมช่องจดโน้ตสั้นๆ
   - **Weekly Review:** กล่องสรุปบทเรียนประจำสัปดาห์ 3 ข้อ (สิ่งที่ทำได้ดี / อุปสรรค / โฟกัสสัปดาห์หน้า)
   - **Quick Action FAB (`+`):** เพิ่มเป้าหมายด่วน, จดรายจ่ายใน 3 วินาที, หรือเริ่มตารางออกกำลังกายทันที

2. **💪 ออกกำลัง (Workout Tracker)**
   - **1-Tap Routine Templates & Exercise Library:** เริ่มตารางฝึก (`Upper Body A`, `Lower Body & Core`, `Cardio Zone 2`) ได้ในปุ่มเดียว หรือเพิ่มท่าเอง (รองรับทั้ง `kg × reps` และ `เวลา / ระยะทาง`)
   - **Set Logging + Previous + PR Badge:** แสดงสถิติครั้งล่าสุด (`Previous`) เปรียบเทียบทุกท่า และแจ้งเตือน `🏆 PR` อัตโนมัติเมื่อทำลายสถิติน้ำหนักเดิม
   - **Epoch-Accurate Rest Timer:** นับถอยหลังพักเซ็ตอัตโนมัติแม่นยำแม้ปิดหน้าจอ พร้อมสั่นเตือนและ Notification เมื่อครบเวลา
   - **Cross-Module Auto-Sync:** กดจบการฝึกแล้วระบบติ๊ก `#Workout = สำเร็จ (Done)` ในหน้าวันนี้และบันทึกกลับไปยัง Health Connect อัตโนมัติ

3. **📅 ปฏิทิน (Calendar Sync)**
   - ปฏิทินรายเดือนพร้อมจุดสีแยกหมวดหมู่ (`ออกกำลังกาย`, `งาน/นัดหมาย`, `บิลรายจ่ายประจำ`)
   - ซิงก์และเพิ่มนัดหมายใหม่ลงปฏิทินหลักของเครื่องได้โดยตรง

4. **💰 การเงิน (Expense Tracker)**
   - **Dual Budget Bar:** แยก **งบผันแปรรายวัน** (`#Food` + `#Transport`) ออกจาก **งบรวมรายเดือน** (`#Car`, `#Utilities`, `#Learning` และบิลประจำ) เพื่อไม่ให้การจ่ายบิลรายเดือนทำให้งบค่ากินรายวันเพี้ยน
   - **Recurring Bills:** จัดการบิลรายเดือน/รายปี กดบันทึกจ่ายได้ใน 1 แตะ พร้อมส่งออกไฟล์ `.csv` (รองรับภาษาไทยบน Excel)

5. **📊 สถิติ (Stats & Summary)**
   - **Streak Counter แยกตาม `#Tag`:** นับต่อเนื่องทั้งโหมด `Done` และ `Minimum` เพื่อรักษาความสม่ำเสมอระยะยาวตลอดปี 2570
   - **GitHub-style Contribution Heatmap:** ตารางความสม่ำเสมอ 24 สัปดาห์
   - **Quarterly Milestones (Q1–Q4/2570) & Workout Volume Chart:** ติดตามเปอร์เซ็นต์ความคืบหน้ารายสัปดาห์/รายไตรมาส และกราฟ Volume การยกเวท

6. **🛡️ ระบบสำรองข้อมูล Offline-First (JSON Backup & Restore)**
   - สำรองข้อมูลทุกตารางลงไฟล์ `.json` และกู้คืนข้ามเครื่องได้ 100% ผ่าน Android Storage Access Framework (ไม่ขอสิทธิ์เข้าถึงไฟล์เกินจำเป็น)
   - ระบบเตือนเช็กอินเบาๆ ช่วงค่ำ (`21:00`) ด้วย `WorkManager` เฉพาะวันที่ยังไม่ได้บันทึกข้อมูล

---

## 🚀 วิธี Build APK อัตโนมัติบน GitHub Actions (ไม่ต้องลง Android Studio)

1. สร้าง GitHub Repository ใหม่ (เช่น `GROW2570`)
2. Push โค้ดโปรเจกต์นี้ขึ้น Branch `main`:
   ```bash
   cd /home/nopakun-sangon/Trans/grow2570
   git remote add origin https://github.com/<USERNAME>/GROW2570.git
   git push -u origin main
   ```
3. GitHub Actions (`.github/workflows/build-apk.yml`) จะคอมไพล์และอัปโหลดไฟล์ `GROW2570-v1.0.0-debug.apk` ขึ้นทั้งหน้า **Actions Artifacts** และหน้า **GitHub Releases** (ดาวน์โหลดลงมือถือ/แท็บเล็ตได้ทันทีโดยไม่ต้อง Login)

