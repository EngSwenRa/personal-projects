// Ride Sharing web page: plain JavaScript, talks to the Java server's JSON API.
"use strict";

// Same server when served over http; fall back to localhost if opened as a file.
const API = location.protocol.startsWith("http") ? "" : "http://localhost:8080";

const $ = (id) => document.getElementById(id);

// ===================================================================
// API helper
// ===================================================================

/** Calls the API and returns the JSON body; throws Error(message) on failure. */
async function api(path, options = {}) {
  let res;
  try {
    res = await fetch(API + "/api" + path, {
      ...options,
      headers: options.body ? { "Content-Type": "application/json" } : undefined,
    });
  } catch {
    throw new Error("Cannot reach the server. Is ./run-server.sh running?");
  }
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.error || `Request failed (HTTP ${res.status})`);
  return data;
}

// ===================================================================
// Small UI helpers
// ===================================================================

/** Creates an element with optional text and attributes (text is never parsed as HTML). */
function el(tag, text, attrs = {}) {
  const e = document.createElement(tag);
  if (text != null) e.textContent = text;
  for (const [k, v] of Object.entries(attrs)) e.setAttribute(k, v);
  return e;
}

/** Builds a table row; cells is a list of [label, text-or-Node]. */
function row(cells) {
  const tr = el("tr");
  for (const [label, value] of cells) {
    const td = el("td", null, { "data-label": label });
    if (value instanceof Node) td.append(value);
    else td.textContent = value;
    tr.append(td);
  }
  return tr;
}

/** Shows one "No results" row spanning the table. */
function emptyRow(tbody, cols, text) {
  const td = el("td", text, { colspan: cols, class: "empty" });
  tbody.replaceChildren(el("tr"));
  tbody.firstChild.append(td);
}

/** Status line: "loading", "error" or a plain message. */
function setStatus(id, kind, text) {
  const box = $(id);
  box.className = "status" + (kind === "error" ? " error" : "");
  box.replaceChildren();
  if (kind === "loading") box.append(el("span", null, { class: "spinner" }), "Loading…");
  else box.textContent = text || "";
}

let toastTimer;
function toast(text) {
  const t = $("toast");
  t.textContent = text;
  t.classList.add("show");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => t.classList.remove("show"), 2800);
}

/** Opens the confirm dialog; resolves true if the user pressed Delete. */
function confirmDelete(title, text) {
  const d = $("confirmDialog");
  $("confirmTitle").textContent = title;
  $("confirmText").textContent = text;
  d.returnValue = "";
  d.showModal();
  return new Promise((resolve) =>
    d.addEventListener("close", () => resolve(d.returnValue === "ok"), { once: true }));
}

function deleteButton(onClick) {
  const b = el("button", "Delete", { type: "button", class: "link-danger" });
  b.addEventListener("click", onClick);
  return b;
}

const plural = (n, word) => `${n} ${word}${n === 1 ? "" : "s"}`;

// ===================================================================
// Validation (same rules as the Phase 1 classes)
// ===================================================================

const rules = {
  id: (v) => /^\d+$/.test(v) || "ID must be a whole number.",
  required: (v) => v !== "" || "This field is required.",
  noComma: (v) => !v.includes(",") || "Commas are not allowed.",
  email: (v) => /^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(v) || "Enter a valid email address.",
  phone: (v) => /^\d{10}$/.test(v) || "Phone must be exactly 10 digits.",
  plate: (v) => /^[A-Z]{3}\d{4}$/.test(v) || "Plate must be 3 capital letters then 4 digits (ABC1234).",
  vehicle: (v) => ["SEDAN", "LUXURY_SEDAN", "SUV", "VAN"].includes(v) || "Choose a vehicle type.",
  date: (v) => validDate(v) || "Use MM/DD/YYYY HH:MM, e.g. 10/28/2026 08:45.",
};

/** True if text is MM/DD/YYYY HH:MM with month 1-12, day 1-31, hour 0-23, minute 0-59. */
function validDate(text) {
  const m = /^(\d{2})\/(\d{2})\/(\d{4}) (\d{2}):(\d{2})$/.exec(text);
  if (!m) return false;
  const [mo, d, , h, mi] = m.slice(1).map(Number);
  return mo >= 1 && mo <= 12 && d >= 1 && d <= 31 && h <= 23 && mi <= 59;
}

/** Turns MM/DD/YYYY HH:MM into a sortable number (YYYYMMDDHHMM). */
function dateKey(text) {
  const [, mo, d, y, h, mi] = /^(\d{2})\/(\d{2})\/(\d{4}) (\d{2}):(\d{2})$/.exec(text);
  return Number(y + mo + d + h + mi);
}

/**
 * Checks each named field of a form against its rules.
 * Marks bad inputs, returns the trimmed values, or null if something is wrong.
 */
function validate(form, schema) {
  const values = {};
  let firstError = null;
  for (const [name, checks] of Object.entries(schema)) {
    const input = form.elements[name];
    const value = input.value.trim();
    values[name] = value;
    let error = null;
    for (const check of checks) {
      const result = rules[check](value);
      if (result !== true) { error = result; break; }
    }
    input.setAttribute("aria-invalid", error ? "true" : "false");
    if (error && !firstError) firstError = { input, error };
  }
  if (firstError) {
    showFormError(form, firstError.error);
    firstError.input.focus();
    return null;
  }
  return values;
}

const showFormError = (form, text) => (form.querySelector(".form-error").textContent = text);

/** Runs an async form submit with the button disabled; shows any error in the form. */
async function submitting(form, work) {
  const btn = form.querySelector('button[type="submit"]');
  btn.disabled = true;
  showFormError(form, "");
  try {
    await work();
    form.closest("dialog").close();
  } catch (e) {
    showFormError(form, e.message);
  } finally {
    btn.disabled = false;
  }
}

/** Opens a dialog with a clean form. */
function openDialog(id) {
  const d = $(id);
  const form = d.querySelector("form");
  form.reset();
  showFormError(form, "");
  form.querySelectorAll("[aria-invalid]").forEach((i) => i.removeAttribute("aria-invalid"));
  d.showModal();
  if (id === "rideDialog") prepareRideForm();
  form.querySelector("input:not([type=radio]), select")?.focus();
}

// ===================================================================
// Summary + tabs + theme
// ===================================================================

async function loadSummary() {
  try {
    const s = await api("/summary");
    $("summary").textContent =
      `${plural(s.riders, "rider")} · ${plural(s.drivers, "driver")} · ` +
      `${plural(s.rides, "ride")} (${s.privateRides} private, ${s.sharedRides} shared)`;
  } catch (e) {
    $("summary").textContent = e.message;
  }
}

const loaders = {}; // tab name -> function that (re)loads its table

function showTab(name) {
  document.querySelectorAll(".tab").forEach((t) =>
    t.setAttribute("aria-selected", String(t.dataset.tab === name)));
  document.querySelectorAll(".panel").forEach((p) => (p.hidden = p.id !== "panel-" + name));
  try { localStorage.setItem("tab", name); } catch { /* storage may be blocked */ }
  loaders[name]();
}

/** Cycles system -> light -> dark; stored per browser. */
function setupTheme() {
  const order = ["system", "light", "dark"];
  const icons = { system: "🌓", light: "☀️", dark: "🌙" };
  let theme = "system";
  try { theme = localStorage.getItem("theme") || "system"; } catch { /* ignore */ }
  const apply = () => {
    if (theme === "system") delete document.documentElement.dataset.theme;
    else document.documentElement.dataset.theme = theme;
    $("themeBtn").textContent = icons[theme];
    $("themeBtn").title = "Theme: " + theme;
  };
  $("themeBtn").addEventListener("click", () => {
    theme = order[(order.indexOf(theme) + 1) % order.length];
    try { localStorage.setItem("theme", theme); } catch { /* ignore */ }
    apply();
  });
  apply();
}

/** Shows the text box + Search button only when the selected mode needs text. */
function bindSearchMode(selectId, inputId, goId, placeholders, extra) {
  const select = $(selectId), input = $(inputId), go = $(goId);
  const update = () => {
    const mode = select.value;
    const needsText = mode in placeholders;
    input.hidden = !needsText;
    go.hidden = !needsText && !(extra && extra(mode));
    input.placeholder = placeholders[mode] || "";
    input.value = "";
  };
  select.addEventListener("change", () => {
    update();
    if (!$(inputId).hidden) input.focus();
  });
  update();
}

// ===================================================================
// Riders tab
// ===================================================================

loaders.riders = async function loadRiders() {
  const mode = $("riderMode").value;
  const text = $("riderQuery").value.trim();
  if (mode !== "all" && !text) {
    setStatus("riderStatus", "", "Type something to search for.");
    return;
  }
  const path = mode === "all" ? "/riders" : `/riders?${mode}=${encodeURIComponent(text)}`;
  setStatus("riderStatus", "loading");
  try {
    const riders = await api(path);
    renderRiders(riders);
    setStatus("riderStatus", "", plural(riders.length, "rider"));
  } catch (e) {
    setStatus("riderStatus", "error", e.message);
  }
};

function renderRiders(riders) {
  const tbody = $("riderRows");
  if (!riders.length) return emptyRow(tbody, 7, "No results found.");
  tbody.replaceChildren(...riders.map((r) => {
    const tr = row([
      ["ID", String(r.id)], ["Name", r.name], ["Email", r.email], ["Phone", r.phone],
      ["Home city", r.homeCity], ["Rides", String(r.rideCount)],
      ["", deleteButton(() => removeRider(r))],
    ]);
    tr.lastChild.className = "actions-cell";
    return tr;
  }));
}

async function removeRider(r) {
  const ok = await confirmDelete(`Delete rider ${r.name}?`,
    r.rideCount === 0 ? `Rider ${r.id} has no rides.`
      : `Rider ${r.id} is on ${plural(r.rideCount, "ride")}. Their private rides will be deleted ` +
        `and they will be taken off shared rides (a shared ride with nobody left is deleted).`);
  if (!ok) return;
  try {
    const res = await api(`/riders/${r.id}`, { method: "DELETE" });
    toast(`Rider ${r.name} deleted (${plural(res.ridesDeleted, "ride")} removed)`);
    loaders.riders();
    loadSummary();
  } catch (e) {
    setStatus("riderStatus", "error", e.message);
  }
}

$("riderForm").addEventListener("submit", (ev) => {
  ev.preventDefault();
  const form = ev.target;
  const v = validate(form, {
    id: ["required", "id"], name: ["required", "noComma"], email: ["required", "email", "noComma"],
    phone: ["required", "phone"], homeCity: ["required", "noComma"],
  });
  if (!v) return;
  submitting(form, async () => {
    const r = await api("/riders", { method: "POST", body: JSON.stringify({ ...v, id: Number(v.id) }) });
    toast(`Rider ${r.name} added`);
    loaders.riders();
    loadSummary();
  });
});

// ===================================================================
// Drivers tab
// ===================================================================

loaders.drivers = async function loadDrivers() {
  const mode = $("driverMode").value;
  const text = mode === "type" ? $("driverType").value : $("driverQuery").value.trim();
  if (mode !== "all" && !text) {
    setStatus("driverStatus", "", "Type something to search for.");
    return;
  }
  const path = mode === "all" ? "/drivers" : `/drivers?${mode}=${encodeURIComponent(text)}`;
  setStatus("driverStatus", "loading");
  try {
    const drivers = await api(path);
    renderDrivers(drivers);
    setStatus("driverStatus", "", plural(drivers.length, "driver"));
  } catch (e) {
    setStatus("driverStatus", "error", e.message);
  }
};

function renderDrivers(drivers) {
  const tbody = $("driverRows");
  if (!drivers.length) return emptyRow(tbody, 7, "No results found.");
  tbody.replaceChildren(...drivers.map((d) => {
    const tr = row([
      ["ID", String(d.id)], ["Name", d.name], ["Phone", d.phone], ["Plate", d.plate],
      ["Vehicle", d.vehicleType.replace("_", " ")], ["Rides", String(d.rideCount)],
      ["", deleteButton(() => removeDriver(d))],
    ]);
    tr.lastChild.className = "actions-cell";
    return tr;
  }));
}

async function removeDriver(d) {
  const ok = await confirmDelete(`Delete driver ${d.name}?`,
    d.rideCount === 0 ? `Driver ${d.id} has no rides.`
      : `All ${plural(d.rideCount, "ride")} assigned to driver ${d.id} (private and shared) will be deleted too.`);
  if (!ok) return;
  try {
    const res = await api(`/drivers/${d.id}`, { method: "DELETE" });
    toast(`Driver ${d.name} deleted (${plural(res.ridesDeleted, "ride")} removed)`);
    loaders.drivers();
    loadSummary();
  } catch (e) {
    setStatus("driverStatus", "error", e.message);
  }
}

$("driverForm").addEventListener("submit", (ev) => {
  ev.preventDefault();
  const form = ev.target;
  form.elements.plate.value = form.elements.plate.value.toUpperCase();
  const v = validate(form, {
    id: ["required", "id"], name: ["required", "noComma"], phone: ["required", "phone"],
    plate: ["required", "plate"], vehicleType: ["vehicle"],
  });
  if (!v) return;
  submitting(form, async () => {
    const d = await api("/drivers", { method: "POST", body: JSON.stringify({ ...v, id: Number(v.id) }) });
    toast(`Driver ${d.name} added`);
    loaders.drivers();
    loadSummary();
  });
});

// ===================================================================
// Rides tab
// ===================================================================

loaders.rides = async function loadRides() {
  const mode = $("rideMode").value;
  const text = $("rideQuery").value.trim();
  const showParticipants = mode === "participants";
  $("rideTableWrap").hidden = showParticipants;
  $("partTableWrap").hidden = !showParticipants;
  if (mode !== "all" && !text) {
    setStatus("rideStatus", "", mode === "rider" ? "Type a rider's full name." : "Type a pickup location.");
    return;
  }
  setStatus("rideStatus", "loading");
  try {
    if (showParticipants) {
      const riders = await api(`/rides/participants?pickup=${encodeURIComponent(text)}`);
      renderParticipants(riders);
      setStatus("rideStatus", "", `${plural(riders.length, "rider")} on shared rides from ${text}`);
    } else {
      const path = mode === "all" ? "/rides" : `/rides?${mode}=${encodeURIComponent(text)}`;
      const rides = await api(path);
      renderRides(rides);
      if (mode === "all") fillPickupList(rides);
      setStatus("rideStatus", "", plural(rides.length, "ride"));
    }
  } catch (e) {
    setStatus("rideStatus", "error", e.message);
  }
};

function renderRides(rides) {
  const tbody = $("rideRows");
  if (!rides.length) return emptyRow(tbody, 6, "No results found.");
  tbody.replaceChildren(...rides.map((r) => {
    const badge = el("span", r.type === "SHARED" ? "Shared" : "Private",
      { class: "badge" + (r.type === "SHARED" ? " shared" : "") });
    const place = (loc, time) => {
      const div = el("div", loc);
      div.append(el("div", time, { class: "muted" }));
      return div;
    };
    const chips = el("div", null, { class: "chips" });
    r.riders.forEach((x) => chips.append(el("span", `${x.name} (${x.id})`, { class: "chip" })));
    return row([
      ["Ride", String(r.rideId)], ["Type", badge],
      ["Pickup", place(r.pickupLocation, r.pickupTime)],
      ["Drop-off", place(r.dropoffLocation, r.dropoffTime)],
      ["Driver", `${r.driver.name} (${r.driver.id})`], ["Riders", chips],
    ]);
  }));
}

function renderParticipants(riders) {
  const tbody = $("partRows");
  if (!riders.length) return emptyRow(tbody, 5, "No shared ride riders at this pickup location.");
  tbody.replaceChildren(...riders.map((r) => row([
    ["ID", String(r.id)], ["Name", r.name], ["Email", r.email], ["Phone", r.phone], ["Home city", r.homeCity],
  ])));
}

/** Fills the pickup-location suggestions from the known rides. */
function fillPickupList(rides) {
  const names = [...new Set(rides.map((r) => r.pickupLocation))].sort();
  $("pickupList").replaceChildren(...names.map((n) => el("option", null, { value: n })));
}

// ----- Add ride form -----

let allRiders = [];               // loaded when the dialog opens
const selectedRiders = new Set(); // rider IDs ticked in the picker

const rideType = () => $("rideForm").elements.type.value;

/** Loads drivers and riders for the pickers. */
async function prepareRideForm() {
  selectedRiders.clear();
  $("riderFilter").value = "";
  const driverSelect = $("rideDriver");
  driverSelect.replaceChildren(el("option", "Loading…", { value: "" }));
  $("riderPickList").replaceChildren(el("p", "Loading riders…", { class: "muted" }));
  try {
    const [drivers, riders] = await Promise.all([api("/drivers"), api("/riders")]);
    allRiders = riders;
    driverSelect.replaceChildren(el("option", "Choose a driver…", { value: "" }),
      ...drivers.map((d) => el("option", `${d.name} (${d.id}) · ${d.vehicleType.replace("_", " ")} · ${d.plate}`, { value: d.id })));
    renderRiderPicker();
  } catch (e) {
    showFormError($("rideForm"), e.message);
  }
}

/** Draws the rider list: radio buttons for private, checkboxes for shared. */
function renderRiderPicker() {
  const shared = rideType() === "SHARED";
  $("riderPickLabel").textContent = shared ? "Riders (pick 2 or more)" : "Rider (pick 1)";
  const filter = $("riderFilter").value.trim().toLowerCase();
  const shown = allRiders.filter((r) =>
    !filter || r.name.toLowerCase().includes(filter) || String(r.id) === filter || r.homeCity.toLowerCase().includes(filter));
  const list = $("riderPickList");
  if (!shown.length) return list.replaceChildren(el("p", "No riders match.", { class: "muted" }));
  list.replaceChildren(...shown.map((r) => {
    const box = el("input", null, { type: shared ? "checkbox" : "radio", name: "riderPick", value: r.id });
    box.checked = selectedRiders.has(r.id);
    box.addEventListener("change", () => {
      if (!shared) selectedRiders.clear();
      if (box.checked) selectedRiders.add(r.id); else selectedRiders.delete(r.id);
      updatePickedSummary();
    });
    const label = el("label");
    label.append(box, `${r.name} (${r.id})`, el("span", " · " + r.homeCity, { class: "muted" }));
    return label;
  }));
  updatePickedSummary();
}

function updatePickedSummary() {
  const names = allRiders.filter((r) => selectedRiders.has(r.id)).map((r) => r.name);
  $("pickedSummary").textContent = names.length ? "Selected: " + names.join(", ") : "None selected";
}

$("riderFilter").addEventListener("input", renderRiderPicker);
$("rideForm").addEventListener("change", (ev) => {
  if (ev.target.name === "type") {
    // Switching to private keeps at most one rider
    if (rideType() === "PRIVATE" && selectedRiders.size > 1) selectedRiders.clear();
    renderRiderPicker();
  }
});

$("rideForm").addEventListener("submit", (ev) => {
  ev.preventDefault();
  const form = ev.target;
  const v = validate(form, {
    pickupLocation: ["required", "noComma"], dropoffLocation: ["required", "noComma"],
    pickupTime: ["required", "date"], dropoffTime: ["required", "date"],
  });
  if (!v) return;
  if (dateKey(v.pickupTime) >= dateKey(v.dropoffTime)) {
    form.elements.dropoffTime.setAttribute("aria-invalid", "true");
    return showFormError(form, "The drop-off time must be after the pickup time.");
  }
  if (!form.elements.driverId.value) return showFormError(form, "Choose a driver.");
  const type = rideType();
  const riderIds = [...selectedRiders];
  if (type === "PRIVATE" && riderIds.length !== 1) return showFormError(form, "Pick exactly 1 rider.");
  if (type === "SHARED" && riderIds.length < 2) return showFormError(form, "A shared ride needs at least 2 riders.");

  submitting(form, async () => {
    const ride = await api("/rides", {
      method: "POST",
      body: JSON.stringify({ ...v, type, driverId: Number(form.elements.driverId.value), riderIds }),
    });
    toast(`Ride #${ride.rideId} scheduled`);
    loaders.rides();
    loadSummary();
  });
});

// ===================================================================
// Start-up wiring
// ===================================================================

document.querySelectorAll(".tab").forEach((t) => t.addEventListener("click", () => showTab(t.dataset.tab)));
document.querySelectorAll("[data-open]").forEach((b) => b.addEventListener("click", () => openDialog(b.dataset.open)));

// Cancel buttons close without validating
document.querySelectorAll('dialog button[value="cancel"]').forEach((b) =>
  b.addEventListener("click", (ev) => { ev.preventDefault(); b.closest("dialog").close("cancel"); }));

// Search forms: Enter or the Search button reloads; changing a "no text" mode reloads at once
for (const name of ["rider", "driver", "ride"]) {
  $(name + "Search").addEventListener("submit", (ev) => { ev.preventDefault(); loaders[name + "s"](); });
}
bindSearchMode("riderMode", "riderQuery", "riderGo",
  { city: "Home city, e.g. RiyadhSouth", name: "Exact full name", id: "Rider ID", email: "Email address" });
bindSearchMode("driverMode", "driverQuery", "driverGo", { id: "Driver ID", plate: "Plate, e.g. ABC1234" },
  (mode) => mode === "type");
bindSearchMode("rideMode", "rideQuery", "rideGo",
  { pickup: "Pickup location, e.g. RiyadhSouth", rider: "Rider full name", participants: "Pickup location of the shared ride" });

$("riderMode").addEventListener("change", () => { if ($("riderMode").value === "all") loaders.riders(); });
$("driverMode").addEventListener("change", () => {
  const mode = $("driverMode").value;
  $("driverType").hidden = mode !== "type";
  if (mode === "all" || mode === "type") loaders.drivers();
});
$("driverType").addEventListener("change", () => loaders.drivers());
$("rideMode").addEventListener("change", () => {
  if ($("rideMode").value === "all") loaders.rides();
  else { $("rideTableWrap").hidden = $("rideMode").value === "participants"; $("partTableWrap").hidden = !$("rideTableWrap").hidden; }
});

setupTheme();
loadSummary();
let startTab = "riders";
try { startTab = localStorage.getItem("tab") || "riders"; } catch { /* ignore */ }
showTab(["riders", "drivers", "rides"].includes(startTab) ? startTab : "riders");
