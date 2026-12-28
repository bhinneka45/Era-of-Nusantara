(function () {
  "use strict";

  const REPO = "bhinneka45/Era-of-Nusantara";
  const RELEASES_URL = `https://github.com/${REPO}/releases`;
  const API_UJI = `https://api.github.com/repos/${REPO}/releases/tags/uji`;
  const API_RELEASES = `https://api.github.com/repos/${REPO}/releases?per_page=20`;
  const NOTES_RAW = `https://raw.githubusercontent.com/${REPO}/main/app/src/main/assets/catatan_rilis.txt`;

  // Sticky header elevation
  const header = document.getElementById("siteHeader");
  function updateHeader() {
    header.classList.toggle("scrolled", window.scrollY > 20);
  }
  window.addEventListener("scroll", updateHeader, { passive: true });
  updateHeader();

  // Mobile menu toggle
  const menuToggle = document.getElementById("menuToggle");
  const navLinks = document.getElementById("navLinks");
  menuToggle.addEventListener("click", () => {
    const open = navLinks.classList.toggle("open");
    menuToggle.setAttribute("aria-expanded", String(open));
  });
  navLinks.querySelectorAll("a").forEach((a) => {
    a.addEventListener("click", () => {
      navLinks.classList.remove("open");
      menuToggle.setAttribute("aria-expanded", "false");
    });
  });

  // Kingdom tabs
  const tabBtns = document.querySelectorAll(".tab-btn");
  const panels = document.querySelectorAll(".kingdom-panel");
  tabBtns.forEach((btn) => {
    btn.addEventListener("click", () => {
      const target = btn.dataset.kingdom;
      tabBtns.forEach((b) => {
        const active = b === btn;
        b.classList.toggle("active", active);
        b.setAttribute("aria-selected", String(active));
      });
      panels.forEach((p) => {
        p.classList.toggle("active", p.id === `panel-${target}`);
      });
    });
  });

  // Buildings filter
  const filterBtns = document.querySelectorAll(".filter-btn");
  const cards = document.querySelectorAll(".building-card");
  filterBtns.forEach((btn) => {
    btn.addEventListener("click", () => {
      const filter = btn.dataset.filter;
      filterBtns.forEach((b) => b.classList.toggle("active", b === btn));
      cards.forEach((card) => {
        const show = filter === "all" || card.dataset.category === filter;
        card.classList.toggle("hidden", !show);
      });
    });
  });

  // Formatting helpers
  function formatMB(bytes) {
    if (!bytes || isNaN(bytes)) return "±43,0 MB";
    return (bytes / (1024 * 1024)).toFixed(1).replace(".", ",") + " MB";
  }

  function formatDateID(iso) {
    if (!iso) return "";
    try {
      const d = new Date(iso);
      return d.toLocaleDateString("id-ID", { day: "numeric", month: "short", year: "numeric" });
    } catch {
      return "";
    }
  }

  function setText(id, text) {
    const el = document.getElementById(id);
    if (el && text) el.textContent = text;
  }

  function buildNumber(tag) {
    const m = /^build-(\d+)$/.exec(tag || "");
    return m ? parseInt(m[1], 10) : -1;
  }

  // Fetch latest release metadata from GitHub Releases API (hanya info & arsip; tombol unduh berlink tetap ke berkas APK)
  async function loadReleaseInfo() {
    try {
      const [ujiRes, listRes] = await Promise.all([
        fetch(API_UJI),
        fetch(API_RELEASES),
      ]);

      let apkSize = null;
      let publishedAt = null;
      let latestBuildTag = null;

      if (ujiRes.ok) {
        const uji = await ujiRes.json();
        publishedAt = uji.published_at;
        const apk = (uji.assets || []).find((a) => a.name.toLowerCase().endsWith(".apk"));
        if (apk) {
          apkSize = apk.size;
        }
      }

      if (listRes.ok) {
        const list = await listRes.json();
        const archive = list
          .filter((r) => /^build-\d+$/.test(r.tag_name))
          .sort((a, b) => buildNumber(b.tag_name) - buildNumber(a.tag_name));
        if (archive.length > 0) {
          latestBuildTag = archive[0].tag_name;
          renderArchive(archive.slice(0, 5));
        }
      }

      const buildLabel = latestBuildTag
        ? `Build ${latestBuildTag.replace("build-", "")}`
        : "Beta terbaru";
      const sizeLabel = formatMB(apkSize);
      const dateLabel = formatDateID(publishedAt);

      setText("metaBuild", buildLabel);
      setText("metaSize", sizeLabel);
      if (dateLabel) setText("metaDate", dateLabel);

      setText("dlBuild", `${buildLabel} (Beta)`);
      setText("dlSize", `${sizeLabel} (APK)`);
      if (dateLabel) setText("dlDate", dateLabel);
      setText("dlSubtitle", `Rilis saat ini masih tahap Beta (Uji). Tombol di bawah langsung mengunduh APK dari GitHub Releases resmi (${REPO}).`);
    } catch {
      // Nilai fallback pada HTML tetap ditampilkan dan tombol tetap mengarah ke RELEASES_URL
      void RELEASES_URL;
    }
  }

  function renderArchive(releases) {
    const wrap = document.getElementById("archiveItems");
    if (!wrap || !releases.length) return;
    wrap.innerHTML = "";
    releases.forEach((rel) => {
      const apk = (rel.assets || []).find((a) => a.name.toLowerCase().endsWith(".apk"));
      const row = document.createElement("div");
      row.className = "archive-item";
      const label = document.createElement("span");
      const date = formatDateID(rel.published_at);
      label.textContent = `${rel.tag_name}${date ? " · " + date : ""}`;
      const link = document.createElement("a");
      link.href = rel.html_url || RELEASES_URL;
      link.target = "_blank";
      link.rel = "noopener";
      link.textContent = apk ? `Lihat (${formatMB(apk.size)})` : "Lihat →";
      row.appendChild(label);
      row.appendChild(link);
      wrap.appendChild(row);
    });
  }

  // Fetch latest release notes from catatan_rilis.txt
  async function loadReleaseNotes() {
    try {
      const res = await fetch(NOTES_RAW);
      if (!res.ok) return;
      const text = await res.text();
      const lines = text.split("\n").map((line) => line.trim());
      const firstDate = lines.find((line) => /^\d{1,2}\s+\w+\s+\d{4}$/.test(line));
      if (firstDate) {
        setText("releaseNotesDate", firstDate);
      }
      const bullets = lines
        .filter((line) => line.startsWith("- "))
        .map((line) => line.slice(2).trim())
        .slice(0, 14);
      if (!bullets.length) return;
      const ul = document.getElementById("releaseNotesList");
      ul.innerHTML = "";
      bullets.forEach((item) => {
        const li = document.createElement("li");
        li.textContent = item;
        ul.appendChild(li);
      });
    } catch {
      // Fallback HTML notes remain visible
    }
  }

  // Tombol Stabil: linknya tetap (releases/tag/stabil). Aktif begitu rilis bertag
  // `stabil` terbit.
  const tombolStabil = document.querySelectorAll(".js-stabil");
  tombolStabil.forEach((t) =>
    t.addEventListener("click", (e) => {
      if (t.classList.contains("is-segera")) e.preventDefault();
    })
  );
  // Keterangan tiap saluran diambil dari rilisnya, jadi selalu mengikuti terbitan terbaru.
  // Linknya sendiri tetap (releases/download/<tag>/...). Saluran tanpa rilis: "segera hadir".
  async function loadChannel(tag, info, tombol, teks) {
    try {
      const res = await fetch(`https://api.github.com/repos/${REPO}/releases/tags/${tag}`);
      if (res.status === 404) {
        tombol.forEach((t) => {
          t.classList.add("is-segera");
          t.setAttribute("aria-disabled", "true");
        });
        setText(info, "Belum tersedia.");
        return;
      }
      if (!res.ok) return;
      const rel = await res.json();
      const apk = (rel.assets || []).find((a) => a.name.toLowerCase().endsWith(".apk"));
      if (!apk) return;
      setText(info, `Terbit ${formatDateID(apk.updated_at)}, ${formatMB(apk.size)}.`);
      if (teks) {
        tombol.forEach((t) => {
          t.classList.remove("is-segera");
          t.removeAttribute("aria-disabled");
          t.textContent = teks;
        });
      }
    } catch {
      // Tampilan bawaan HTML tetap dipakai
    }
  }

  const tombolAlpha = document.querySelectorAll(".js-alpha");
  tombolAlpha.forEach((t) =>
    t.addEventListener("click", (e) => {
      if (t.classList.contains("is-segera")) e.preventDefault();
    })
  );

  loadChannel("stabil", "infoStabil", tombolStabil, "Unduh Stabil");
  loadChannel("uji", "infoBeta", [], null);
  loadChannel("alpha", "infoAlpha", tombolAlpha, null);
  loadReleaseInfo();
  loadReleaseNotes();
})();
