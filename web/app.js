(() => {
  "use strict";

  const STORAGE_KEY = "absen_bentenna_web_v1";
  const CLASSES = ["Kelas 1", "Kelas 2", "Kelas 3", "Kelas 4", "Kelas 5", "Kelas 6"];
  const STATUS_META = {
    HADIR: { label: "Hadir", cls: "b-hadir" },
    TERLAMBAT: { label: "Terlambat", cls: "b-terlambat" },
    IZIN: { label: "Izin", cls: "b-izin" },
    SAKIT: { label: "Sakit", cls: "b-sakit" },
    ALPA: { label: "Alpa", cls: "b-alpa" }
  };

  function defaultState() {
    return {
      profile: {
        schoolName: "UPT SD Negeri 029 Bentenna",
        teacherName: "Guru SDN 029 Bentenna",
        homeroomClass: "Semua Kelas",
        principalName: "",
        principalNip: "",
        arrivalCutoff: "07:30",
        departureStart: "12:00",
        autoOpenWhatsApp: true
      },
      students: [],
      attendance: {} // key: `${dateKey}_${studentId}`
    };
  }

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return defaultState();
      const parsed = JSON.parse(raw);
      return {
        profile: { ...defaultState().profile, ...(parsed.profile || {}) },
        students: Array.isArray(parsed.students) ? parsed.students : [],
        attendance: parsed.attendance && typeof parsed.attendance === "object" ? parsed.attendance : {}
      };
    } catch (_) {
      return defaultState();
    }
  }

  function saveState() {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  }

  let state = loadState();
  let activeTab = "home";
  let scanMode = "CHECK_IN";
  let studentClassFilter = "Semua";
  let reportTab = "daily";
  let reportClassFilter = "Semua";
  let selectedDateKey = todayDateKey();
  let selectedMonthKey = currentMonthKey();
  let html5Qr = null;
  let cameraRunning = false;
  let lastScanText = "";
  let lastScanAt = 0;

  // --- Safe DOM & String Helpers ---
  function el(tag, attrs = {}, children = []) {
    const node = document.createElement(tag);
    for (const [k, v] of Object.entries(attrs)) {
      if (v === undefined || v === null) continue;
      if (k === "className") node.className = v;
      else if (k === "textContent") node.textContent = v;
      else if (k.startsWith("on") && typeof v === "function") node.addEventListener(k.slice(2).toLowerCase(), v);
      else node.setAttribute(k, String(v));
    }
    const list = Array.isArray(children) ? children : [children];
    for (const child of list) {
      if (child === null || child === undefined || child === false) continue;
      node.appendChild(typeof child === "string" ? document.createTextNode(child) : child);
    }
    return node;
  }

  function clearNode(node) {
    while (node.firstChild) node.removeChild(node.firstChild);
  }

  function $(id) {
    return document.getElementById(id);
  }

  function showToast(msg) {
    const t = $("toast");
    t.textContent = msg;
    t.classList.add("show");
    clearTimeout(showToast._timer);
    showToast._timer = setTimeout(() => t.classList.remove("show"), 2600);
  }

  function normalizePhone(raw) {
    const digits = String(raw || "").replace(/\D/g, "");
    if (digits.startsWith("62")) return digits.slice(0, 20);
    if (digits.startsWith("0")) return ("62" + digits.slice(1)).slice(0, 20);
    if (digits.startsWith("8")) return ("62" + digits).slice(0, 20);
    return digits.slice(0, 20);
  }

  function pad2(n) {
    return String(n).padStart(2, "0");
  }

  function todayDateKey() {
    const d = new Date();
    return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`;
  }

  function currentMonthKey() {
    const d = new Date();
    return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}`;
  }

  function currentTimeHHmmss() {
    const d = new Date();
    return `${pad2(d.getHours())}:${pad2(d.getMinutes())}:${pad2(d.getSeconds())}`;
  }

  function shortTime(t) {
    return t && t.length >= 5 ? t.slice(0, 5) : "--:--";
  }

  function greetingByHour() {
    const h = new Date().getHours();
    if (h >= 4 && h <= 10) return "Selamat Pagi";
    if (h <= 14) return "Selamat Siang";
    if (h <= 17) return "Selamat Sore";
    return "Selamat Malam";
  }

  function parseDateKey(dk) {
    const [y, m, d] = String(dk).split("-").map(Number);
    return new Date(y, (m || 1) - 1, d || 1);
  }

  function formatDisplayDate(dk) {
    return parseDateKey(dk).toLocaleDateString("id-ID", {
      weekday: "long",
      day: "numeric",
      month: "long",
      year: "numeric"
    });
  }

  function formatDisplayMonth(mk) {
    const [y, m] = String(mk).split("-").map(Number);
    return new Date(y, (m || 1) - 1, 1).toLocaleDateString("id-ID", {
      month: "long",
      year: "numeric"
    });
  }

  function shiftDate(dk, delta) {
    const d = parseDateKey(dk);
    d.setDate(d.getDate() + delta);
    return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`;
  }

  function shiftMonth(mk, delta) {
    const [y, m] = String(mk).split("-").map(Number);
    const d = new Date(y, (m || 1) - 1 + delta, 1);
    return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}`;
  }

  function isLate(timeHHmmss, cutoffHHmm) {
    const [sh, sm] = timeHHmmss.slice(0, 5).split(":").map(Number);
    const [ch, cm] = String(cutoffHHmm || "07:30").split(":").map(Number);
    return sh * 60 + sm > ch * 60 + cm;
  }

  function safeId(raw) {
    return String(raw || "").replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 48) || "id";
  }

  function csvCell(val) {
    let s = String(val ?? "");
    if (/^[=+\-@\t\r]/.test(s)) s = "'" + s;
    return `"${s.replace(/"/g, '""')}"`;
  }

  function downloadFile(fileName, content, mimeType) {
    const blob = new Blob([content], { type: mimeType });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = fileName;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  function beep(freq = 880) {
    try {
      const ctx = new (window.AudioContext || window.webkitAudioContext)();
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.frequency.value = freq;
      gain.gain.value = 0.08;
      osc.start();
      setTimeout(() => { osc.stop(); ctx.close(); }, 130);
    } catch (_) {}
  }

  // --- WhatsApp Templates ---
  function getTeacherSignature() {
    return (state.profile.teacherName || "").trim() || "Guru / Operator Presensi";
  }

  function buildArrivalMessage(rec) {
    const statusLabel = {
      HADIR: "Hadir (Tepat Waktu)",
      TERLAMBAT: "Hadir (Terlambat)",
      IZIN: "Izin",
      SAKIT: "Sakit",
      ALPA: "Belum Hadir / Alpa"
    }[rec.status] || rec.status;
    const noteLine = rec.notes ? `\nKet.   : ${rec.notes}` : "";
    return [
      `*${state.profile.schoolName}*`,
      `${greetingByHour()}, Yth. Bapak/Ibu *${rec.parentName || "Orang Tua/Wali"}*.`,
      ``,
      `Info kehadiran ananda:`,
      `Nama   : *${rec.studentName}* (${rec.className})`,
      `Tgl    : ${formatDisplayDate(rec.dateKey)}`,
      `Status : *${statusLabel}*`,
      `Jam    : ${rec.checkInTime ? shortTime(rec.checkInTime) + " WITA" : "-"}${noteLine}`,
      ``,
      `Salam hangat,`,
      `*${getTeacherSignature()}*`
    ].join("\n");
  }

  function buildDepartureMessage(rec) {
    const inText = rec.checkInTime ? shortTime(rec.checkInTime) + " WITA" : "-";
    const outText = rec.checkOutTime ? shortTime(rec.checkOutTime) + " WITA" : "-";
    return [
      `*${state.profile.schoolName}*`,
      `${greetingByHour()}, Yth. Bapak/Ibu *${rec.parentName || "Orang Tua/Wali"}*.`,
      ``,
      `Ananda telah *PULANG*:`,
      `Nama   : *${rec.studentName}* (${rec.className})`,
      `Tgl    : ${formatDisplayDate(rec.dateKey)}`,
      `Datang : ${inText} | Pulang: *${outText}*`,
      ``,
      `Mohon pastikan tiba di rumah dengan selamat.`,
      ``,
      `Salam hangat,`,
      `*${getTeacherSignature()}*`
    ].join("\n");
  }

  function openWhatsApp(rawPhone, message) {
    const phone = normalizePhone(rawPhone);
    if (phone.length < 8) {
      showToast("Nomor WhatsApp orang tua belum valid.");
      return false;
    }
    const url = `https://wa.me/${phone}?text=${encodeURIComponent(message)}`;
    window.open(url, "_blank", "noopener,noreferrer");
    return true;
  }

  function buildMessageForRecord(rec, mode) {
    return mode === "CHECK_OUT" && rec.checkOutTime
      ? buildDepartureMessage(rec)
      : buildArrivalMessage(rec);
  }

  // --- Attendance Core ---
  function getTodayRecords() {
    const today = todayDateKey();
    const activeIds = new Set(state.students.map((s) => s.id));
    return Object.values(state.attendance)
      .filter((r) => r.dateKey === today && activeIds.has(r.studentId))
      .sort((a, b) => (b.checkOutTime || b.checkInTime || "").localeCompare(a.checkOutTime || a.checkInTime || ""));
  }

  function getRecordsForDate(dk) {
    const map = {};
    for (const r of Object.values(state.attendance)) {
      if (r.dateKey === dk) map[r.studentId] = r;
    }
    return map;
  }

  function getRecordsForMonth(mk) {
    return Object.values(state.attendance).filter((r) => r.monthKey === mk);
  }

  function computeSummary(students, recMap) {
    let hadir = 0, telat = 0, pulang = 0, izin = 0, sakit = 0, alpa = 0;
    for (const s of students) {
      const r = recMap[s.id];
      if (!r) continue;
      if (r.status === "HADIR") hadir++;
      else if (r.status === "TERLAMBAT") telat++;
      else if (r.status === "IZIN") izin++;
      else if (r.status === "SAKIT") sakit++;
      else if (r.status === "ALPA") alpa++;
      if (r.checkOutTime) pulang++;
    }
    return {
      total: students.length,
      hadir,
      telat,
      pulang,
      izin,
      sakit,
      alpa,
      hadirTotal: hadir + telat
    };
  }

  function recordScanForStudent(student, mode) {
    const dateKey = todayDateKey();
    const monthKey = dateKey.slice(0, 7);
    const id = `${dateKey}_${student.id}`;
    const existing = state.attendance[id];
    const nowTime = currentTimeHHmmss();

    if (mode === "CHECK_IN" && existing && existing.checkInTime) {
      beep(520);
      openScanResultModal(student, existing, mode, true, `${student.fullName} sudah tercatat datang pukul ${shortTime(existing.checkInTime)}.`);
      return;
    }
    if (mode === "CHECK_OUT" && existing && existing.checkOutTime) {
      beep(520);
      openScanResultModal(student, existing, mode, true, `${student.fullName} sudah tercatat pulang pukul ${shortTime(existing.checkOutTime)}.`);
      return;
    }

    let rec;
    if (mode === "CHECK_IN") {
      const late = isLate(nowTime, state.profile.arrivalCutoff);
      const status = late ? "TERLAMBAT" : "HADIR";
      rec = {
        id,
        studentId: student.id,
        studentName: student.fullName,
        nisn: student.nisn,
        className: student.className,
        parentName: student.parentName,
        parentPhone: student.parentPhone,
        dateKey,
        monthKey,
        status,
        checkInTime: nowTime,
        checkOutTime: existing ? existing.checkOutTime : "",
        waCheckInSent: false,
        waCheckOutSent: existing ? existing.waCheckOutSent : false,
        notes: existing ? existing.notes : "",
        recordedMethod: "QR"
      };
      state.attendance[id] = rec;
      saveState();
      beep(880);
      const msg = `${late ? "Terlambat" : "Hadir tepat waktu"} pukul ${shortTime(nowTime)}.`;
      openScanResultModal(student, rec, mode, false, msg);
    } else {
      rec = existing
        ? { ...existing, checkOutTime: nowTime, studentName: student.fullName, className: student.className, parentName: student.parentName, parentPhone: student.parentPhone }
        : {
            id,
            studentId: student.id,
            studentName: student.fullName,
            nisn: student.nisn,
            className: student.className,
            parentName: student.parentName,
            parentPhone: student.parentPhone,
            dateKey,
            monthKey,
            status: "HADIR",
            checkInTime: "",
            checkOutTime: nowTime,
            waCheckInSent: false,
            waCheckOutSent: false,
            notes: "Pulang tanpa catatan datang",
            recordedMethod: "QR"
          };
      state.attendance[id] = rec;
      saveState();
      beep(980);
      openScanResultModal(student, rec, mode, false, `Tercatat pulang pukul ${shortTime(nowTime)}.`);
    }

    renderAll();
    if (state.profile.autoOpenWhatsApp && normalizePhone(student.parentPhone).length >= 8) {
      if (openWhatsApp(student.parentPhone, buildMessageForRecord(rec, mode))) {
        markWaSent(rec.id, mode);
      }
    }
  }

  function markWaSent(attId, mode) {
    const rec = state.attendance[attId];
    if (!rec) return;
    if (mode === "CHECK_OUT") rec.waCheckOutSent = true;
    else rec.waCheckInSent = true;
    saveState();
    renderAll();
  }

  function handleQrDecoded(raw) {
    const cleaned = String(raw || "").trim();
    if (!cleaned) return;
    const now = Date.now();
    if (cleaned === lastScanText && now - lastScanAt < 3500) return;
    lastScanText = cleaned;
    lastScanAt = now;

    if (state.students.length === 0) {
      showToast("Belum ada data murid. Tambahkan di tab Murid.");
      return;
    }
    const matched = state.students.find(
      (s) =>
        s.qrCodeValue.toLowerCase() === cleaned.toLowerCase() ||
        s.nisn.toLowerCase() === cleaned.toLowerCase() ||
        s.id === cleaned
    );
    if (!matched) {
      beep(380);
      showToast(`QR "${cleaned}" tidak cocok dengan data murid.`);
      return;
    }
    recordScanForStudent(matched, scanMode);
  }

  // --- Camera Scanner ---
  async function startCamera() {
    if (cameraRunning) return;
    if (typeof Html5Qrcode === "undefined") {
      showToast("Modul pemindai belum siap. Gunakan koneksi internet atau pilih manual.");
      return;
    }
    try {
      $("qrPlaceholder").style.display = "none";
      if (!html5Qr) html5Qr = new Html5Qrcode("qr-reader");
      await html5Qr.start(
        { facingMode: "environment" },
        { fps: 10, qrbox: { width: 220, height: 220 } },
        (decodedText) => handleQrDecoded(decodedText),
        () => {}
      );
      cameraRunning = true;
      $("toggleCameraBtn").textContent = "Matikan Kamera";
    } catch (_) {
      $("qrPlaceholder").style.display = "block";
      showToast("Izin kamera ditolak atau kamera tidak tersedia.");
    }
  }

  async function stopCamera() {
    if (!cameraRunning || !html5Qr) return;
    try {
      await html5Qr.stop();
    } catch (_) {}
    cameraRunning = false;
    $("toggleCameraBtn").textContent = "Aktifkan Kamera";
    $("qrPlaceholder").style.display = "block";
  }

  // --- Modals ---
  function openModal(buildFn) {
    const content = $("modalContent");
    clearNode(content);
    buildFn(content);
    $("modalBackdrop").classList.add("open");
  }

  function closeModal() {
    $("modalBackdrop").classList.remove("open");
  }

  function modalHeader(title) {
    return el("div", { className: "modal-head" }, [
      el("h3", { className: "card-title", textContent: title }),
      el("button", { className: "icon-btn", type: "button", textContent: "✕", onClick: closeModal })
    ]);
  }

  function openScanResultModal(student, rec, mode, already, msg) {
    const st = STATUS_META[rec.status] || STATUS_META.HADIR;
    openModal((root) => {
      root.appendChild(modalHeader(already ? "Sudah Tercatat" : "Presensi Berhasil!"));
      root.appendChild(el("div", { style: "text-align:center;margin-bottom:14px;" }, [
        el("div", { style: "font-size:42px;margin-bottom:6px;", textContent: already ? "⚠️" : "✅" }),
        el("div", { style: "font-family:var(--font-display);font-size:20px;font-weight:700;color:var(--emerald);", textContent: student.fullName }),
        el("div", { style: "margin:8px 0;display:flex;justify-content:center;gap:6px;" }, [
          el("span", { className: `badge ${st.cls}`, textContent: st.label }),
          rec.checkOutTime ? el("span", { className: "badge b-pulang", textContent: "Pulang" }) : null
        ]),
        el("div", { className: "muted mono", textContent: `${student.className} • NISN ${student.nisn}` })
      ]));
      root.appendChild(el("div", { className: "card", style: "background:var(--surface-alt);margin-bottom:12px;" }, [
        el("div", { style: "font-weight:600;font-size:14px;", textContent: msg }),
        el("div", { className: "muted", textContent: `Wali: ${student.parentName} (+${student.parentPhone})` })
      ]));
      root.appendChild(el("button", {
        className: "btn btn-wa btn-full",
        type: "button",
        textContent: mode === "CHECK_OUT" ? "💬 Kirim Laporan Pulang via WA" : "💬 Kirim Laporan Datang via WA",
        onClick: () => {
          if (openWhatsApp(student.parentPhone, buildMessageForRecord(rec, mode))) {
            markWaSent(rec.id, mode);
          }
        }
      }));
      root.appendChild(el("button", {
        className: "btn btn-outline btn-full mt-12",
        type: "button",
        textContent: "Lanjut Scan Berikutnya",
        onClick: closeModal
      }));
    });
  }

  function openStudentFormModal(existing = null) {
    openModal((root) => {
      root.appendChild(modalHeader(existing ? "Ubah Data Murid" : "Tambah Murid Baru"));
      const nameInput = el("input", { className: "input", type: "text", value: existing?.fullName || "", placeholder: "Contoh: Ahmad Fauzan" });
      const nisnInput = el("input", { className: "input", type: "text", inputmode: "numeric", value: existing?.nisn || "", placeholder: "Contoh: 0123456789" });
      const genderSel = el("select", {}, [
        el("option", { value: "L", textContent: "Laki-laki" }),
        el("option", { value: "P", textContent: "Perempuan" })
      ]);
      genderSel.value = existing?.gender || "L";
      const classSel = el("select", {}, CLASSES.map((c) => el("option", { value: c, textContent: c })));
      classSel.value = existing?.className || "Kelas 1";
      const parentInput = el("input", { className: "input", type: "text", value: existing?.parentName || "", placeholder: "Nama ayah / ibu / wali" });
      const phoneInput = el("input", { className: "input", type: "tel", value: existing?.parentPhone || "", placeholder: "081234567890" });

      root.appendChild(el("div", { className: "field" }, [el("label", { textContent: "Nama Lengkap Murid *" }), nameInput]));
      root.appendChild(el("div", { className: "btn-row" }, [
        el("div", { className: "field" }, [el("label", { textContent: "NISN *" }), nisnInput]),
        el("div", { className: "field" }, [el("label", { textContent: "Kelas *" }), classSel])
      ]));
      root.appendChild(el("div", { className: "field" }, [el("label", { textContent: "Jenis Kelamin" }), genderSel]));
      root.appendChild(el("div", { className: "field" }, [el("label", { textContent: "Nama Orang Tua / Wali *" }), parentInput]));
      root.appendChild(el("div", { className: "field" }, [
        el("label", { textContent: "Nomor WhatsApp Orang Tua *" }),
        phoneInput,
        el("span", { className: "muted", style: "font-size:11.5px;", textContent: "Otomatis diubah ke format internasional 628..." })
      ]));

      root.appendChild(el("div", { className: "btn-row mt-12" }, [
        el("button", { className: "btn btn-outline", type: "button", textContent: "Batal", onClick: closeModal }),
        el("button", {
          className: "btn btn-primary",
          type: "button",
          textContent: "Simpan",
          onClick: () => {
            const fullName = nameInput.value.trim();
            const nisn = nisnInput.value.trim();
            const parentName = parentInput.value.trim();
            const parentPhone = normalizePhone(phoneInput.value);
            if (!fullName || !nisn || !parentName || parentPhone.length < 8) {
              showToast("Lengkapi nama, NISN, nama wali, dan nomor WA (min. 8 digit).");
              return;
            }
            const student = {
              id: existing?.id || `stu_${Date.now()}`,
              fullName,
              nisn,
              gender: genderSel.value,
              className: classSel.value,
              parentName,
              parentPhone,
              qrCodeValue: existing?.qrCodeValue || `BENTENNA-${safeId(nisn)}`
            };
            if (existing) {
              state.students = state.students.map((s) => (s.id === existing.id ? student : s));
            } else {
              state.students.push(student);
            }
            saveState();
            renderAll();
            closeModal();
            showToast(`Data ${student.fullName} tersimpan.`);
            if (!existing) openQrCardModal(student);
          }
        })
      ]));
    });
  }

  function openQrCardModal(student) {
    openModal((root) => {
      root.appendChild(modalHeader("Kartu Presensi QR"));
      const qrBox = el("div", { className: "qr-canvas-box" });
      root.appendChild(el("div", { className: "qr-card-preview" }, [
        el("div", { className: "qr-card-head" }, [
          el("div", { style: "font-weight:700;font-size:13px;letter-spacing:0.04em;", textContent: "KARTU PRESENSI QR MURID" }),
          el("div", { style: "font-size:12px;color:#CBEFE5;margin-top:2px;", textContent: state.profile.schoolName })
        ]),
        el("div", { className: "qr-card-body" }, [
          qrBox,
          el("div", { style: "font-family:var(--font-display);font-size:18px;font-weight:700;", textContent: student.fullName }),
          el("div", { className: "mono", style: "color:var(--emerald);font-weight:700;font-size:13px;margin-top:4px;", textContent: `${student.className} • NISN ${student.nisn}` }),
          el("div", { className: "muted", style: "margin-top:4px;", textContent: `Wali: ${student.parentName} (+${student.parentPhone})` }),
          el("div", { className: "mono", style: "font-size:11px;color:#7A8882;margin-top:6px;", textContent: student.qrCodeValue })
        ])
      ]));

      if (typeof QRCode !== "undefined") {
        new QRCode(qrBox, {
          text: student.qrCodeValue,
          width: 190,
          height: 190,
          colorDark: "#0A3B30",
          colorLight: "#FFFFFF",
          correctLevel: QRCode.CorrectLevel.M
        });
      } else {
        qrBox.appendChild(el("div", { className: "mono", textContent: student.qrCodeValue }));
      }

      root.appendChild(el("button", {
        className: "btn btn-primary btn-full",
        type: "button",
        textContent: "📥 Unduh Kartu QR (PNG)",
        onClick: () => downloadQrCardPng(student, qrBox)
      }));
      root.appendChild(el("button", {
        className: "btn btn-wa btn-full mt-12",
        type: "button",
        textContent: "💬 Kirim Info Kartu ke WA Orang Tua",
        onClick: () => {
          const msg = `*${state.profile.schoolName}*\nYth. Bapak/Ibu *${student.parentName}*, kode presensi QR ananda:\nNama  : *${student.fullName}* (${student.className})\nNISN  : ${student.nisn}\nKode  : \`${student.qrCodeValue}\`\n\nMohon dibawa setiap hari sekolah.\n\nSalam hangat,\n*${getTeacherSignature()}*`;
          openWhatsApp(student.parentPhone, msg);
        }
      }));
    });
  }

  function downloadQrCardPng(student, qrBox) {
    const srcCanvas = qrBox.querySelector("canvas");
    if (!srcCanvas) {
      showToast("QR sedang disiapkan, coba sebentar lagi.");
      return;
    }
    const w = 720, h = 980;
    const c = document.createElement("canvas");
    c.width = w; c.height = h;
    const ctx = c.getContext("2d");
    ctx.fillStyle = "#F7F8F5";
    ctx.fillRect(0, 0, w, h);
    ctx.fillStyle = "#FFFFFF";
    ctx.fillRect(28, 28, w - 56, h - 56);
    ctx.fillStyle = "#0E6B58";
    ctx.fillRect(28, 28, w - 56, 170);
    ctx.fillStyle = "#C98A18";
    ctx.fillRect(28, 198, w - 56, 10);
    ctx.fillStyle = "#FFFFFF";
    ctx.textAlign = "center";
    ctx.font = "bold 28px sans-serif";
    ctx.fillText("KARTU PRESENSI QR MURID", w / 2, 102);
    ctx.fillStyle = "#CBEFE5";
    ctx.font = "22px sans-serif";
    ctx.fillText(state.profile.schoolName.toUpperCase(), w / 2, 148);
    ctx.fillStyle = "#E3F5EF";
    ctx.fillRect(140, 250, 440, 440);
    ctx.drawImage(srcCanvas, 170, 280, 380, 380);
    ctx.fillStyle = "#141E1A";
    ctx.font = "bold 34px sans-serif";
    ctx.fillText(student.fullName.slice(0, 28), w / 2, 760);
    ctx.fillStyle = "#0E6B58";
    ctx.font = "bold 24px sans-serif";
    ctx.fillText(`${student.className}  •  NISN ${student.nisn}`, w / 2, 810);
    ctx.fillStyle = "#52605A";
    ctx.font = "21px sans-serif";
    ctx.fillText(`Wali: ${student.parentName}`, w / 2, 855);
    ctx.fillStyle = "#7A8882";
    ctx.font = "18px monospace";
    ctx.fillText(student.qrCodeValue, w / 2, 900);
    c.toBlob((blob) => {
      if (!blob) return;
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `QR_${safeId(student.fullName)}_${safeId(student.nisn)}.png`;
      a.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
      showToast("Kartu QR berhasil diunduh.");
    }, "image/png");
  }

  function openManualLookupModal() {
    openModal((root) => {
      root.appendChild(modalHeader(`Catat ${scanMode === "CHECK_IN" ? "Datang" : "Pulang"} Manual`));
      const qInput = el("input", { className: "input", type: "search", placeholder: "Cari nama murid, NISN, atau kelas..." });
      const listEl = el("div", { style: "display:flex;flex-direction:column;gap:8px;margin-top:12px;max-height:55vh;overflow-y:auto;" });

      function draw() {
        clearNode(listEl);
        const q = qInput.value.trim().toLowerCase();
        const items = state.students.filter(
          (s) => !q || s.fullName.toLowerCase().includes(q) || s.nisn.toLowerCase().includes(q) || s.className.toLowerCase().includes(q)
        );
        if (items.length === 0) {
          listEl.appendChild(el("div", { className: "muted", style: "text-align:center;padding:18px;", textContent: "Belum ada murid yang cocok." }));
          return;
        }
        for (const s of items) {
          listEl.appendChild(el("button", {
            className: "item-card",
            type: "button",
            style: "width:100%;text-align:left;cursor:pointer;",
            onClick: () => {
              closeModal();
              recordScanForStudent(s, scanMode);
            }
          }, [
            el("div", { className: `avatar ${s.gender === "P" ? "female" : ""}`, textContent: s.fullName.slice(0, 1).toUpperCase() }),
            el("div", { className: "item-body" }, [
              el("div", { className: "item-name", textContent: s.fullName }),
              el("div", { className: "item-meta mono", textContent: `${s.className} • NISN ${s.nisn}` })
            ])
          ]));
        }
      }
      qInput.addEventListener("input", draw);
      root.appendChild(qInput);
      root.appendChild(listEl);
      draw();
    });
  }

  function openManualStatusModal(student, dateKey) {
    const id = `${dateKey}_${student.id}`;
    const existing = state.attendance[id];
    openModal((root) => {
      root.appendChild(modalHeader("Atur Kehadiran Manual"));
      root.appendChild(el("div", { className: "muted", style: "margin-bottom:12px;", textContent: `${student.fullName} • ${formatDisplayDate(dateKey)}` }));
      const sel = el("select", {}, Object.entries(STATUS_META).map(([k, m]) => el("option", { value: k, textContent: m.label })));
      sel.value = existing?.status || "HADIR";
      const noteInput = el("textarea", { rows: "3", placeholder: "Catatan (mis. surat izin dari orang tua)" });
      noteInput.value = existing?.notes || "";
      root.appendChild(el("div", { className: "field" }, [el("label", { textContent: "Status Kehadiran" }), sel]));
      root.appendChild(el("div", { className: "field" }, [el("label", { textContent: "Catatan (Opsional)" }), noteInput]));
      root.appendChild(el("div", { className: "btn-row" }, [
        el("button", { className: "btn btn-outline", type: "button", textContent: "Batal", onClick: closeModal }),
        el("button", {
          className: "btn btn-primary",
          type: "button",
          textContent: "Simpan Status",
          onClick: () => {
            const st = sel.value;
            const keepTimes = st === "HADIR" || st === "TERLAMBAT";
            state.attendance[id] = {
              id,
              studentId: student.id,
              studentName: student.fullName,
              nisn: student.nisn,
              className: student.className,
              parentName: student.parentName,
              parentPhone: student.parentPhone,
              dateKey,
              monthKey: dateKey.slice(0, 7),
              status: st,
              checkInTime: keepTimes ? (existing?.checkInTime || currentTimeHHmmss()) : "",
              checkOutTime: keepTimes ? (existing?.checkOutTime || "") : "",
              waCheckInSent: existing?.waCheckInSent || false,
              waCheckOutSent: existing?.waCheckOutSent || false,
              notes: noteInput.value.trim().slice(0, 300),
              recordedMethod: "MANUAL"
            };
            saveState();
            renderAll();
            closeModal();
            showToast(`Status ${student.fullName} diperbarui ke ${STATUS_META[st].label}.`);
          }
        })
      ]));
      if (existing) {
        root.appendChild(el("button", {
          className: "btn btn-outline btn-full mt-12",
          type: "button",
          style: "color:#b91c1c;border-color:#fca5a5;",
          textContent: "🗑 Hapus Laporan Kehadiran Ini",
          onClick: () => {
            if (confirm(`Hapus laporan kehadiran ${student.fullName} pada ${formatDisplayDate(dateKey)}?`)) {
              delete state.attendance[id];
              saveState();
              renderAll();
              closeModal();
              showToast(`Laporan kehadiran ${student.fullName} dihapus.`);
            }
          }
        }));
      }
    });
  }

  function openSettingsModal() {
    openModal((root) => {
      root.appendChild(modalHeader("Pengaturan Sekolah & Data"));
      const p = state.profile;
      const schoolInput = el("input", { className: "input", value: p.schoolName });
      const teacherInput = el("input", { className: "input", value: p.teacherName });
      const cutoffInput = el("input", { className: "input mono", type: "time", value: p.arrivalCutoff });
      const departInput = el("input", { className: "input mono", type: "time", value: p.departureStart });
      const waCheck = el("input", { type: "checkbox" });
      waCheck.checked = !!p.autoOpenWhatsApp;

      root.appendChild(el("div", { className: "field" }, [el("label", { textContent: "Nama Sekolah" }), schoolInput]));
      root.appendChild(el("div", { className: "field" }, [el("label", { textContent: "Nama Guru / Operator" }), teacherInput]));
      root.appendChild(el("div", { className: "btn-row" }, [
        el("div", { className: "field" }, [el("label", { textContent: "Batas Datang" }), cutoffInput]),
        el("div", { className: "field" }, [el("label", { textContent: "Jam Pulang" }), departInput])
      ]));
      root.appendChild(el("div", { className: "switch-row" }, [
        el("span", { style: "font-size:13.5px;font-weight:600;", textContent: "Buka WhatsApp Otomatis" }),
        el("label", { className: "toggle" }, [waCheck, el("span", { className: "toggle-slider" })])
      ]));

      root.appendChild(el("button", {
        className: "btn btn-primary btn-full mt-12",
        type: "button",
        textContent: "Simpan Pengaturan",
        onClick: () => {
          state.profile.schoolName = schoolInput.value.trim() || "UPT SD Negeri 029 Bentenna";
          state.profile.teacherName = teacherInput.value.trim() || "Guru SDN 029 Bentenna";
          state.profile.arrivalCutoff = cutoffInput.value || "07:30";
          state.profile.departureStart = departInput.value || "12:00";
          state.profile.autoOpenWhatsApp = waCheck.checked;
          saveState();
          renderAll();
          closeModal();
          showToast("Pengaturan sekolah tersimpan.");
        }
      }));

      // Backup & Restore JSON
      root.appendChild(el("hr", { style: "border:0;border-top:1px solid var(--border);margin:16px 0;" }));
      root.appendChild(el("div", { style: "font-weight:700;font-size:13.5px;margin-bottom:8px;", textContent: "Cadangan Data (Backup Offline)" }));
      const fileInput = el("input", { type: "file", accept: "application/json", style: "display:none;" });
      fileInput.addEventListener("change", () => {
        const f = fileInput.files?.[0];
        if (!f) return;
        const reader = new FileReader();
        reader.onload = () => {
          try {
            const parsed = JSON.parse(String(reader.result));
            if (Array.isArray(parsed.students) && parsed.attendance) {
              state = {
                profile: { ...defaultState().profile, ...(parsed.profile || {}) },
                students: parsed.students,
                attendance: parsed.attendance
              };
              saveState();
              renderAll();
              closeModal();
              showToast("Data cadangan berhasil dipulihkan.");
            } else {
              showToast("Format file cadangan tidak valid.");
            }
          } catch (_) {
            showToast("Gagal membaca file cadangan.");
          }
        };
        reader.readAsText(f);
      });
      root.appendChild(fileInput);
      root.appendChild(el("div", { className: "btn-row" }, [
        el("button", {
          className: "btn btn-outline",
          type: "button",
          textContent: "⬇️ Unduh Backup",
          onClick: () => downloadFile(`Backup_Absen_Bentenna_${todayDateKey()}.json`, JSON.stringify(state, null, 2), "application/json")
        }),
        el("button", {
          className: "btn btn-outline",
          type: "button",
          textContent: "⬆️ Pulihkan",
          onClick: () => fileInput.click()
        })
      ]));
    });
  }

  // --- Bulk CSV Student Importer ---
  function splitCsvLine(line, delimiter) {
    const out = [];
    let cur = "";
    let inQuotes = false;
    for (let i = 0; i < line.length; i++) {
      const ch = line[i];
      if (ch === '"') {
        if (inQuotes && i + 1 < line.length && line[i + 1] === '"') {
          cur += '"';
          i++;
        } else {
          inQuotes = !inQuotes;
        }
      } else if (ch === delimiter && !inQuotes) {
        out.push(cur);
        cur = "";
      } else {
        cur += ch;
      }
    }
    out.push(cur);
    return out;
  }

  function normalizeHeader(raw) {
    return String(raw || "").trim().toLowerCase().replace(/[\s\-/]+/g, "_");
  }

  function normalizeGender(raw) {
    const g = String(raw || "").trim().toUpperCase();
    return g.startsWith("P") || g === "W" || g === "FEMALE" ? "P" : "L";
  }

  function normalizeClassName(raw) {
    const c = String(raw || "").trim();
    if (!c) return "Kelas 1";
    if (/^[1-6][A-Za-z]?$/.test(c)) return `Kelas ${c.toUpperCase()}`;
    return c.slice(0, 30);
  }

  function buildCsvColumnIndex(headers) {
    function find(keys, excludeFn, fallback) {
      const exact = headers.findIndex((h) => !(excludeFn && excludeFn(h)) && keys.some((k) => h === k));
      if (exact >= 0) return exact;
      const partial = headers.findIndex((h) => !(excludeFn && excludeFn(h)) && keys.some((k) => h.includes(k)));
      return partial >= 0 ? partial : fallback;
    }
    return {
      fullName: find(["nama_lengkap", "nama_murid", "nama_siswa", "nama"], (h) => h.includes("ortu") || h.includes("wali") || h.includes("orang"), 0),
      nisn: find(["nisn"], null, 1),
      nis: find(["nis_lokal", "nis_sekolah", "nis"], (h) => h.includes("nisn"), null),
      gender: find(["jenis_kelamin", "jk", "gender", "kelamin"], null, null),
      className: find(["kelas", "rombel", "class"], null, 4),
      parentName: find(["nama_ortu", "nama_wali", "orang_tua", "ortu", "wali"], null, 5),
      parentPhone: find(["no_wa_ortu", "no_wa", "wa_ortu", "whatsapp", "nomor_wa", "no_hp", "hp", "telepon", "telp", "phone"], null, 6)
    };
  }

  function parseStudentsCsv(rawText) {
    const cleaned = String(rawText || "").replace(/^\uFEFF/, "");
    const rawLines = cleaned.split(/\r?\n/);
    const nonEmpty = [];
    for (let i = 0; i < rawLines.length; i++) {
      if (rawLines[i].trim() !== "") nonEmpty.push({ idx: i, text: rawLines[i] });
    }
    if (nonEmpty.length === 0) {
      return { validStudents: [], newCount: 0, updateCount: 0, errors: [{ line: 1, reason: "File CSV kosong." }] };
    }

    const first = nonEmpty[0].text;
    const semiCount = (first.match(/;/g) || []).length;
    const commaCount = (first.match(/,/g) || []).length;
    const delimiter = semiCount > commaCount ? ";" : ",";

    const headerTokens = splitCsvLine(first, delimiter).map(normalizeHeader);
    const hasHeader = headerTokens.some((h) => h.includes("nama") || h.includes("nisn") || h.includes("kelas") || h.includes("wa"));
    const col = hasHeader
      ? buildCsvColumnIndex(headerTokens)
      : { fullName: 0, nisn: 1, nis: 2, gender: 3, className: 4, parentName: 5, parentPhone: 6 };
    const dataLines = hasHeader ? nonEmpty.slice(1) : nonEmpty;

    const existingByNisn = new Map();
    for (const s of state.students) {
      existingByNisn.set(String(s.nisn || "").trim().toLowerCase(), s);
    }
    const seenNisn = new Set();
    const validStudents = [];
    const errors = [];
    let newCount = 0;
    let updateCount = 0;

    for (const row of dataLines) {
      const lineNum = row.idx + 1;
      const cols = splitCsvLine(row.text, delimiter);
      const fullName = String(cols[col.fullName] ?? "").trim().slice(0, 100);
      const nisn = String(cols[col.nisn] ?? "").trim().replace(/^'/, "").replace(/\s+/g, "").slice(0, 30);
      const nis = col.nis !== null ? String(cols[col.nis] ?? "").trim().replace(/^'/, "").slice(0, 30) : "";
      const gender = normalizeGender(col.gender !== null ? cols[col.gender] : "");
      const className = normalizeClassName(cols[col.className]);
      const parentName = String(cols[col.parentName] ?? "").trim().slice(0, 100);
      const rawPhone = String(cols[col.parentPhone] ?? "").trim().replace(/^'/, "");
      const parentPhone = normalizePhone(rawPhone);

      if (!fullName) {
        errors.push({ line: lineNum, reason: "Nama lengkap kosong" });
        continue;
      }
      if (!nisn) {
        errors.push({ line: lineNum, reason: `${fullName}: NISN kosong` });
        continue;
      }
      if (!parentName) {
        errors.push({ line: lineNum, reason: `${fullName}: Nama orang tua/wali kosong` });
        continue;
      }
      if (parentPhone.length < 8 || parentPhone.length > 20) {
        errors.push({ line: lineNum, reason: `${fullName}: Nomor WA tidak valid` });
        continue;
      }
      const key = nisn.toLowerCase();
      if (seenNisn.has(key)) {
        errors.push({ line: lineNum, reason: `${fullName}: NISN ${nisn} ganda di dalam file` });
        continue;
      }
      seenNisn.add(key);

      const existing = existingByNisn.get(key);
      if (existing) updateCount++;
      else newCount++;

      validStudents.push({
        id: existing ? existing.id : `stu_${Date.now()}_${validStudents.length}`,
        fullName,
        nisn,
        nis: nis || existing?.nis || "",
        gender,
        className,
        parentName,
        parentPhone,
        qrCodeValue: existing?.qrCodeValue || `BENTENNA-${safeId(nisn)}`
      });
    }

    return { validStudents, newCount, updateCount, errors };
  }

  function openCsvPreviewModal(preview) {
    openModal((root) => {
      root.appendChild(modalHeader("Pratinjau Impor CSV Murid"));

      root.appendChild(el("div", { className: "card", style: "background:var(--surface-alt);margin-bottom:12px;" }, [
        el("div", { style: "font-weight:700;font-size:14px;", textContent: `${preview.validStudents.length} murid siap diimpor` }),
        el("div", { className: "muted", style: "margin-top:4px;", textContent: `• ${preview.newCount} murid baru   • ${preview.updateCount} diperbarui (NISN sama)` }),
        preview.errors.length > 0
          ? el("div", { style: "margin-top:6px;font-size:12.5px;font-weight:600;color:var(--alpa-fg);", textContent: `${preview.errors.length} baris dilewati karena data kurang lengkap` })
          : null
      ]));

      if (preview.validStudents.length > 0) {
        const sampleWrap = el("div", { style: "display:flex;flex-direction:column;gap:6px;margin-bottom:12px;" }, [
          el("div", { style: "font-size:12.5px;font-weight:700;color:var(--muted);", textContent: "Contoh data yang akan masuk:" })
        ]);
        for (const s of preview.validStudents.slice(0, 5)) {
          sampleWrap.appendChild(el("div", { className: "item-card", style: "padding:10px 12px;" }, [
            el("div", { className: "item-body" }, [
              el("div", { className: "item-name", style: "font-size:13.5px;", textContent: `${s.fullName} (${s.className})` }),
              el("div", { className: "item-meta mono", style: "font-size:11.5px;", textContent: `NISN ${s.nisn} • Wali: ${s.parentName} (+${s.parentPhone})` })
            ])
          ]));
        }
        if (preview.validStudents.length > 5) {
          sampleWrap.appendChild(el("div", { className: "muted", style: "font-size:12px;", textContent: `...dan ${preview.validStudents.length - 5} murid lainnya.` }));
        }
        root.appendChild(sampleWrap);
      }

      if (preview.errors.length > 0) {
        const errWrap = el("div", { style: "max-height:140px;overflow-y:auto;background:#FDF2F2;border:1px solid #F5CACA;border-radius:10px;padding:10px;margin-bottom:12px;" }, [
          el("div", { style: "font-size:12px;font-weight:700;color:var(--alpa-fg);margin-bottom:4px;", textContent: "Detail baris yang dilewati:" })
        ]);
        for (const err of preview.errors.slice(0, 20)) {
          errWrap.appendChild(el("div", { style: "font-size:12px;color:#7A2727;", textContent: `Baris ${err.line}: ${err.reason}` }));
        }
        if (preview.errors.length > 20) {
          errWrap.appendChild(el("div", { style: "font-size:11.5px;color:#7A2727;margin-top:4px;", textContent: `...dan ${preview.errors.length - 20} baris lainnya.` }));
        }
        root.appendChild(errWrap);
      }

      root.appendChild(el("div", { className: "btn-row" }, [
        el("button", { className: "btn btn-outline", type: "button", textContent: "Batal", onClick: closeModal }),
        preview.validStudents.length > 0
          ? el("button", {
              className: "btn btn-primary",
              type: "button",
              textContent: `Impor ${preview.validStudents.length} Murid`,
              onClick: () => {
                const byId = new Map(state.students.map((s) => [s.id, s]));
                for (const st of preview.validStudents) byId.set(st.id, st);
                state.students = Array.from(byId.values());
                saveState();
                renderAll();
                closeModal();
                showToast(`Impor selesai: ${preview.newCount} baru, ${preview.updateCount} diperbarui.`);
              }
            })
          : null
      ]));
    });
  }

  // --- Rendering ---
  function renderHeader() {
    $("greetingText").textContent = `${greetingByHour()},`;
    $("headerTeacherName").textContent = state.profile.teacherName;
    $("heroSchoolName").textContent = state.profile.schoolName;
    $("scanSchoolSub").textContent = state.profile.schoolName;
    $("reportsSchoolSub").textContent = state.profile.schoolName;
    $("heroTodayDate").textContent = formatDisplayDate(todayDateKey());
    $("homeHoursMeta").textContent = `Batas datang ${state.profile.arrivalCutoff} • Pulang ${state.profile.departureStart}`;
    $("scanAutoWaToggle").checked = !!state.profile.autoOpenWhatsApp;
  }

  function renderHome() {
    const recMap = getRecordsForDate(todayDateKey());
    const sum = computeSummary(state.students, recMap);
    const pct = sum.total > 0 ? Math.round((sum.hadirTotal / sum.total) * 100) : 0;
    const circumference = 2 * Math.PI * 34;
    $("homeProgressRing").setAttribute("stroke-dashoffset", String(circumference * (1 - pct / 100)));
    $("homeRatePct").textContent = `${pct}%`;
    $("homeRateDesc").textContent = `${sum.hadirTotal} dari ${sum.total} murid tercatat hadir`;
    $("kpiHadir").textContent = sum.hadir;
    $("kpiTelat").textContent = sum.telat;
    $("kpiPulang").textContent = sum.pulang;
    $("kpiIzinSakit").textContent = sum.izin + sum.sakit;

    $("homeModeIn").classList.toggle("active", scanMode === "CHECK_IN");
    $("homeModeOut").classList.toggle("active", scanMode === "CHECK_OUT");
    $("homeStartScanBtn").textContent = scanMode === "CHECK_IN" ? "📷 Mulai Scan QR Datang" : "📷 Mulai Scan QR Pulang";
    $("scanModeIn").classList.toggle("active", scanMode === "CHECK_IN");
    $("scanModeOut").classList.toggle("active", scanMode === "CHECK_OUT");

    const feed = getTodayRecords();
    $("homeRecordCount").textContent = `${feed.length} catatan`;
    const list = $("homeFeedList");
    clearNode(list);
    if (feed.length === 0) {
      list.appendChild(el("div", { className: "empty-state" }, [
        el("div", { className: "empty-icon", textContent: "📷" }),
        el("div", { style: "font-weight:700;margin-bottom:4px;", textContent: "Belum Ada Presensi Hari Ini" }),
        el("div", { className: "muted", textContent: state.students.length === 0 ? "Tambahkan data murid di tab Murid lalu mulai scan QR." : "Tekan Mulai Scan QR untuk mencatat kehadiran datang atau pulang." })
      ]));
      return;
    }

    for (const r of feed.slice(0, 20)) {
      const st = STATUS_META[r.status] || STATUS_META.HADIR;
      const mode = r.checkOutTime ? "CHECK_OUT" : "CHECK_IN";
      list.appendChild(el("div", { className: "item-card" }, [
        el("div", { className: "avatar", textContent: r.studentName.slice(0, 1).toUpperCase() }),
        el("div", { className: "item-body" }, [
          el("div", { className: "item-name", textContent: r.studentName }),
          el("div", { className: "item-meta mono", textContent: `${r.className} • Datang ${shortTime(r.checkInTime)}${r.checkOutTime ? " • Pulang " + shortTime(r.checkOutTime) : ""}` }),
          el("div", { className: "item-tags" }, [
            el("span", { className: `badge ${st.cls}`, textContent: st.label }),
            r.checkOutTime ? el("span", { className: "badge b-pulang", textContent: "Pulang" }) : null
          ])
        ]),
        el("button", {
          className: "icon-btn wa",
          type: "button",
          title: "Kirim WA Orang Tua",
          textContent: "💬",
          onClick: () => {
            if (openWhatsApp(r.parentPhone, buildMessageForRecord(r, mode))) markWaSent(r.id, mode);
          }
        })
      ]));
    }
  }

  function renderClassChips(containerId, current, onPick) {
    const row = $(containerId);
    clearNode(row);
    const all = ["Semua", ...CLASSES];
    for (const c of all) {
      row.appendChild(el("button", {
        className: `chip ${current === c ? "active" : ""}`,
        type: "button",
        textContent: c,
        onClick: () => onPick(c)
      }));
    }
  }

  function renderStudents() {
    $("studentsCountSub").textContent = `${state.students.length} murid terdaftar • ${state.profile.schoolName}`;
    renderClassChips("studentClassChips", studentClassFilter, (c) => {
      studentClassFilter = c;
      renderStudents();
    });
    const q = $("studentSearchInput").value.trim().toLowerCase();
    const filtered = state.students
      .filter((s) => (studentClassFilter === "Semua" || s.className === studentClassFilter))
      .filter((s) => !q || s.fullName.toLowerCase().includes(q) || s.nisn.toLowerCase().includes(q) || s.parentName.toLowerCase().includes(q))
      .sort((a, b) => a.className.localeCompare(b.className) || a.fullName.localeCompare(b.fullName));

    const list = $("studentsList");
    clearNode(list);
    if (filtered.length === 0) {
      list.appendChild(el("div", { className: "empty-state" }, [
        el("div", { className: "empty-icon", textContent: "👥" }),
        el("div", { style: "font-weight:700;margin-bottom:4px;", textContent: state.students.length === 0 ? "Belum Ada Data Murid" : "Murid Tidak Ditemukan" }),
        el("div", { className: "muted", style: "margin-bottom:14px;", textContent: "Tambahkan murid beserta nomor WhatsApp orang tua untuk membuat Kartu QR otomatis." }),
        state.students.length === 0
          ? el("button", { className: "btn btn-primary", type: "button", textContent: "+ Tambah Murid Pertama", onClick: () => openStudentFormModal() })
          : null
      ]));
      return;
    }

    for (const s of filtered) {
      list.appendChild(el("div", { className: "item-card" }, [
        el("div", { className: `avatar ${s.gender === "P" ? "female" : ""}`, textContent: s.fullName.slice(0, 1).toUpperCase() }),
        el("div", { className: "item-body" }, [
          el("div", { className: "item-name", textContent: s.fullName }),
          el("div", { className: "item-meta mono", textContent: `${s.className} • NISN ${s.nisn}` }),
          el("div", { className: "item-meta", textContent: `Wali: ${s.parentName} (+${s.parentPhone})` })
        ]),
        el("div", { className: "item-actions" }, [
          el("button", { className: "icon-btn primary", type: "button", title: "Lihat Kartu QR", textContent: "▦", onClick: () => openQrCardModal(s) }),
          el("button", { className: "icon-btn", type: "button", title: "Ubah", textContent: "✎", onClick: () => openStudentFormModal(s) }),
          el("button", {
            className: "icon-btn danger",
            type: "button",
            title: "Hapus",
            textContent: "🗑",
            onClick: () => {
              if (confirm(`Hapus data ${s.fullName} beserta riwayat kehadirannya?`)) {
                state.students = state.students.filter((x) => x.id !== s.id);
                for (const key of Object.keys(state.attendance)) {
                  if (state.attendance[key]?.studentId === s.id) {
                    delete state.attendance[key];
                  }
                }
                saveState();
                renderAll();
                showToast(`${s.fullName} dan riwayat kehadirannya dihapus.`);
              }
            }
          })
        ])
      ]));
    }
  }

  function renderReports() {
    $("reportTabDaily").classList.toggle("active", reportTab === "daily");
    $("reportTabMonthly").classList.toggle("active", reportTab === "monthly");
    $("periodLabel").textContent = reportTab === "daily" ? formatDisplayDate(selectedDateKey) : formatDisplayMonth(selectedMonthKey);
    $("periodSub").textContent = reportTab === "daily" ? "Tanggal laporan harian" : "Bulan rekap";

    renderClassChips("reportClassChips", reportClassFilter, (c) => {
      reportClassFilter = c;
      renderReports();
    });

    const filteredStudents = state.students
      .filter((s) => reportClassFilter === "Semua" || s.className === reportClassFilter)
      .sort((a, b) => a.className.localeCompare(b.className) || a.fullName.localeCompare(b.fullName));

    const summaryCard = $("reportSummaryCard");
    const list = $("reportList");
    clearNode(summaryCard);
    clearNode(list);

    if (reportTab === "daily") {
      const recMap = getRecordsForDate(selectedDateKey);
      const sum = computeSummary(filteredStudents, recMap);
      summaryCard.appendChild(el("div", { className: "mini-strip" }, [
        el("div", { className: "mini-box b-hadir" }, [el("div", { className: "mini-num", textContent: sum.hadir }), el("div", { className: "mini-lbl", textContent: "Hadir" })]),
        el("div", { className: "mini-box b-terlambat" }, [el("div", { className: "mini-num", textContent: sum.telat }), el("div", { className: "mini-lbl", textContent: "Telat" })]),
        el("div", { className: "mini-box b-izin" }, [el("div", { className: "mini-num", textContent: sum.izin }), el("div", { className: "mini-lbl", textContent: "Izin" })]),
        el("div", { className: "mini-box b-sakit" }, [el("div", { className: "mini-num", textContent: sum.sakit }), el("div", { className: "mini-lbl", textContent: "Sakit" })]),
        el("div", { className: "mini-box b-alpa" }, [el("div", { className: "mini-num", textContent: sum.alpa }), el("div", { className: "mini-lbl", textContent: "Alpa" })])
      ]));
      summaryCard.appendChild(el("div", { className: "btn-row" }, [
        el("button", { className: "btn btn-primary", type: "button", textContent: "⬇ CSV Harian", onClick: () => exportDailyCsv(filteredStudents, recMap) }),
        el("button", { className: "btn btn-outline", type: "button", textContent: "📤 Bagikan WA", onClick: () => shareDailyText(filteredStudents, recMap, sum) })
      ]));

      if (filteredStudents.length === 0) {
        list.appendChild(el("div", { className: "empty-state", textContent: "Belum ada data murid untuk ditampilkan." }));
        return;
      }

      for (const s of filteredStudents) {
        const r = recMap[s.id];
        const st = r ? (STATUS_META[r.status] || STATUS_META.HADIR) : null;
        list.appendChild(el("div", { className: "item-card" }, [
          el("div", { className: "item-body" }, [
            el("div", { className: "item-name", textContent: s.fullName }),
            el("div", { className: "item-meta mono", textContent: `${s.className} • Datang ${r?.checkInTime ? shortTime(r.checkInTime) : "--:--"} • Pulang ${r?.checkOutTime ? shortTime(r.checkOutTime) : "--:--"}` }),
            el("div", { className: "item-tags" }, [
              st ? el("span", { className: `badge ${st.cls}`, textContent: st.label }) : el("span", { className: "badge b-neutral", textContent: "Belum Absen" }),
              r?.checkOutTime ? el("span", { className: "badge b-pulang", textContent: "Pulang" }) : null
            ])
          ]),
          el("div", { className: "item-actions" }, [
            el("button", { className: "icon-btn primary", type: "button", title: "Atur Status", textContent: "✎", onClick: () => openManualStatusModal(s, selectedDateKey) }),
            el("button", {
              className: "icon-btn wa",
              type: "button",
              title: "Kirim WA",
              textContent: "💬",
              onClick: () => {
                if (r) {
                  const m = r.checkOutTime ? "CHECK_OUT" : "CHECK_IN";
                  if (openWhatsApp(s.parentPhone, buildMessageForRecord(r, m))) markWaSent(r.id, m);
                } else {
                  const msg = buildArrivalMessage({
                    studentName: s.fullName, nisn: s.nisn, className: s.className,
                    parentName: s.parentName, dateKey: selectedDateKey, status: "ALPA",
                    checkInTime: "", notes: "Mohon konfirmasi kehadiran ananda hari ini."
                  });
                  openWhatsApp(s.parentPhone, msg);
                }
              }
            })
          ])
        ]));
      }
    } else {
      const mRecs = getRecordsForMonth(selectedMonthKey);
      const recaps = filteredStudents.map((s) => {
        const recs = mRecs.filter((r) => r.studentId === s.id);
        let h = 0, t = 0, i = 0, sk = 0, a = 0;
        for (const r of recs) {
          if (r.status === "HADIR") h++;
          else if (r.status === "TERLAMBAT") t++;
          else if (r.status === "IZIN") i++;
          else if (r.status === "SAKIT") sk++;
          else if (r.status === "ALPA") a++;
        }
        const total = recs.length;
        return { student: s, h, t, i, sk, a, total, pct: total > 0 ? Math.round(((h + t) / total) * 100) : 0 };
      });
      const sumAll = recaps.reduce((acc, r) => ({ h: acc.h + r.h, t: acc.t + r.t, i: acc.i + r.i, sk: acc.sk + r.sk, a: acc.a + r.a, tot: acc.tot + r.total }), { h: 0, t: 0, i: 0, sk: 0, a: 0, tot: 0 });
      const avg = sumAll.tot > 0 ? Math.round(((sumAll.h + sumAll.t) / sumAll.tot) * 100) : 0;

      summaryCard.appendChild(el("div", { style: "margin-bottom:12px;" }, [
        el("div", { style: "font-family:var(--font-display);font-weight:700;font-size:15px;", textContent: `Rata-Rata Kehadiran: ${avg}%` }),
        el("div", { className: "muted mono", style: "margin-top:4px;", textContent: `H:${sumAll.h}  T:${sumAll.t}  I:${sumAll.i}  S:${sumAll.sk}  A:${sumAll.a}` })
      ]));
      summaryCard.appendChild(el("div", { className: "btn-row" }, [
        el("button", { className: "btn btn-primary", type: "button", textContent: "⬇ CSV Bulanan", onClick: () => exportMonthlyCsv(recaps) }),
        el("button", { className: "btn btn-outline", type: "button", textContent: "📤 Bagikan Rekap", onClick: () => shareMonthlyText(recaps) })
      ]));

      if (recaps.length === 0) {
        list.appendChild(el("div", { className: "empty-state", textContent: "Belum ada rekap bulanan." }));
        return;
      }

      for (const rc of recaps) {
        list.appendChild(el("div", { className: "item-card", style: "flex-direction:column;align-items:stretch;gap:8px;" }, [
          el("div", { style: "display:flex;justify-content:space-between;align-items:center;" }, [
            el("div", {}, [
              el("div", { className: "item-name", textContent: rc.student.fullName }),
              el("div", { className: "item-meta mono", textContent: `${rc.student.className} • NISN ${rc.student.nisn}` })
            ]),
            el("span", { className: `badge ${rc.pct >= 80 ? "b-hadir" : "b-terlambat"}`, textContent: `${rc.pct}%` })
          ]),
          el("div", { className: "mono", style: "display:flex;justify-content:space-between;font-size:12px;font-weight:600;" }, [
            el("span", { style: "color:var(--hadir-fg)", textContent: `H:${rc.h}` }),
            el("span", { style: "color:var(--telat-fg)", textContent: `T:${rc.t}` }),
            el("span", { style: "color:var(--izin-fg)", textContent: `I:${rc.i}` }),
            el("span", { style: "color:var(--sakit-fg)", textContent: `S:${rc.sk}` }),
            el("span", { style: "color:var(--alpa-fg)", textContent: `A:${rc.a}` })
          ])
        ]));
      }
    }
  }

  function exportDailyCsv(students, recMap) {
    const lines = [
      `Laporan Kehadiran Harian - ${state.profile.schoolName}`,
      `Tanggal,${csvCell(formatDisplayDate(selectedDateKey))}`,
      "",
      "No,NISN,Nama Murid,Kelas,Status,Jam Datang,Jam Pulang,Nama Wali,No WA Wali,Catatan"
    ];
    students.forEach((s, idx) => {
      const r = recMap[s.id];
      lines.push([
        idx + 1,
        csvCell(s.nisn),
        csvCell(s.fullName),
        csvCell(s.className),
        csvCell(r ? (STATUS_META[r.status]?.label || r.status) : "Belum Absen"),
        csvCell(r?.checkInTime || "-"),
        csvCell(r?.checkOutTime || "-"),
        csvCell(s.parentName),
        csvCell(s.parentPhone),
        csvCell(r?.notes || "")
      ].join(","));
    });
    downloadFile(`Laporan_Harian_${selectedDateKey}.csv`, "\uFEFF" + lines.join("\n"), "text/csv;charset=utf-8");
    showToast("CSV Harian berhasil diunduh.");
  }

  function exportMonthlyCsv(recaps) {
    const lines = [
      `Rekap Kehadiran Bulanan - ${state.profile.schoolName}`,
      `Bulan,${csvCell(formatDisplayMonth(selectedMonthKey))}`,
      "",
      "No,NISN,Nama Murid,Kelas,Hadir,Terlambat,Izin,Sakit,Alpa,Total Hari,Persentase"
    ];
    recaps.forEach((r, idx) => {
      lines.push([
        idx + 1,
        csvCell(r.student.nisn),
        csvCell(r.student.fullName),
        csvCell(r.student.className),
        r.h, r.t, r.i, r.sk, r.a, r.total, `${r.pct}%`
      ].join(","));
    });
    downloadFile(`Rekap_Bulanan_${selectedMonthKey}.csv`, "\uFEFF" + lines.join("\n"), "text/csv;charset=utf-8");
    showToast("CSV Bulanan berhasil diunduh.");
  }

  function shareDailyText(students, recMap, sum) {
    const lines = [
      `*LAPORAN KEHADIRAN HARIAN*`,
      state.profile.schoolName,
      `Tanggal: ${formatDisplayDate(selectedDateKey)}`,
      `Hadir: ${sum.hadir} | Telat: ${sum.telat} | Pulang: ${sum.pulang} | Izin: ${sum.izin} | Sakit: ${sum.sakit} | Alpa: ${sum.alpa}`,
      "──────────────────"
    ];
    students.forEach((s, i) => {
      const r = recMap[s.id];
      lines.push(`${i + 1}. ${s.fullName} (${s.className}) — ${r ? STATUS_META[r.status]?.label : "Belum Absen"} [${shortTime(r?.checkInTime)} / ${shortTime(r?.checkOutTime)}]`);
    });
    shareOrCopy(lines.join("\n"));
  }

  function shareMonthlyText(recaps) {
    const lines = [
      `*REKAP KEHADIRAN BULANAN*`,
      state.profile.schoolName,
      `Bulan: ${formatDisplayMonth(selectedMonthKey)}`,
      "──────────────────"
    ];
    recaps.forEach((r, i) => {
      lines.push(`${i + 1}. ${r.student.fullName} (${r.student.className}) — H:${r.h} T:${r.t} I:${r.i} S:${r.sk} A:${r.a} (${r.pct}%)`);
    });
    shareOrCopy(lines.join("\n"));
  }

  function shareOrCopy(text) {
    if (navigator.share) {
      navigator.share({ text }).catch(() => {});
    } else if (navigator.clipboard) {
      navigator.clipboard.writeText(text).then(() => showToast("Laporan disalin ke clipboard.")).catch(() => {});
    } else {
      showToast("Gunakan tombol CSV untuk menyimpan laporan.");
    }
  }

  function renderAll() {
    renderHeader();
    renderHome();
    renderStudents();
    renderReports();
  }

  function switchTab(tab) {
    activeTab = tab;
    document.querySelectorAll(".screen").forEach((s) => s.classList.remove("active"));
    $(`screen-${tab}`).classList.add("active");
    document.querySelectorAll(".nav-item").forEach((n) => n.classList.toggle("active", n.dataset.tab === tab));
    $("addStudentFab").style.display = tab === "students" ? "block" : "none";
    if (tab !== "scan") stopCamera();
    renderAll();
  }

  // --- Wire Events ---
  document.querySelectorAll(".nav-item").forEach((btn) => {
    btn.addEventListener("click", () => switchTab(btn.dataset.tab));
  });
  $("openSettingsBtn").addEventListener("click", openSettingsModal);
  $("homeModeIn").addEventListener("click", () => { scanMode = "CHECK_IN"; renderHome(); });
  $("homeModeOut").addEventListener("click", () => { scanMode = "CHECK_OUT"; renderHome(); });
  $("scanModeIn").addEventListener("click", () => { scanMode = "CHECK_IN"; renderHome(); });
  $("scanModeOut").addEventListener("click", () => { scanMode = "CHECK_OUT"; renderHome(); });
  $("homeStartScanBtn").addEventListener("click", () => switchTab("scan"));
  $("toggleCameraBtn").addEventListener("click", () => (cameraRunning ? stopCamera() : startCamera()));
  $("scanAutoWaToggle").addEventListener("change", (e) => {
    state.profile.autoOpenWhatsApp = e.target.checked;
    saveState();
  });
  $("openManualLookupBtn").addEventListener("click", openManualLookupModal);
  $("importCsvBtn").addEventListener("click", () => $("csvFileInput").click());
  $("csvFileInput").addEventListener("change", (e) => {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const preview = parseStudentsCsv(String(reader.result || ""));
        openCsvPreviewModal(preview);
      } catch (_) {
        showToast("Gagal membaca file CSV.");
      }
    };
    reader.onerror = () => showToast("Gagal membaca file CSV.");
    reader.readAsText(file, "UTF-8");
  });
  $("studentSearchInput").addEventListener("input", renderStudents);
  $("addStudentFab").addEventListener("click", () => openStudentFormModal());
  $("reportTabDaily").addEventListener("click", () => { reportTab = "daily"; renderReports(); });
  $("reportTabMonthly").addEventListener("click", () => { reportTab = "monthly"; renderReports(); });
  $("periodPrevBtn").addEventListener("click", () => {
    if (reportTab === "daily") selectedDateKey = shiftDate(selectedDateKey, -1);
    else selectedMonthKey = shiftMonth(selectedMonthKey, -1);
    renderReports();
  });
  $("periodNextBtn").addEventListener("click", () => {
    if (reportTab === "daily") selectedDateKey = shiftDate(selectedDateKey, 1);
    else selectedMonthKey = shiftMonth(selectedMonthKey, 1);
    renderReports();
  });
  $("modalBackdrop").addEventListener("click", (e) => {
    if (e.target === $("modalBackdrop")) closeModal();
  });

  if ("serviceWorker" in navigator) {
    navigator.serviceWorker.register("/sw.js").catch(() => {});
  }

  renderAll();
})();
