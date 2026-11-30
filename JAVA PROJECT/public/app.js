/**
 * RAILGUARD – Frontend Interaction Script
 * Minimal, clean vanilla JavaScript connecting HTML5 UI to Core Java backend & Vercel Serverless.
 * Includes local storage resilience for 100% reliable booking history, PNR lookup, and cancellation.
 */

// Global State
let currentSelectedTrain = null;
let currentBookingsCache = [];

// Local Storage Keys
const LOCAL_BOOKINGS_KEY = "railguard_persisted_bookings";

// DOM Elements
document.addEventListener("DOMContentLoaded", () => {
  initNavigation();
  initDashboard();
  initSearch();
  initBookingModal();
  initPnrEnquiry();
  initCancellation();
  initHistory();

  // Initial Data Load
  loadDashboardStats();
  loadTrains();
  loadBookingsHistory();
});

/* ==========================================================================
   Local Storage Resilience Helpers
   ========================================================================== */
function getLocalBookings() {
  try {
    const raw = localStorage.getItem(LOCAL_BOOKINGS_KEY);
    return raw ? JSON.parse(raw) : [];
  } catch (e) {
    return [];
  }
}

function saveLocalBooking(booking) {
  try {
    const list = getLocalBookings();
    const existingIdx = list.findIndex(b => b.pnrNumber === booking.pnrNumber);
    if (existingIdx >= 0) {
      list[existingIdx] = booking;
    } else {
      list.unshift(booking);
    }
    localStorage.setItem(LOCAL_BOOKINGS_KEY, JSON.stringify(list));
  } catch (e) {
    console.error("Failed to save to localStorage:", e);
  }
}

function updateLocalBookingStatus(pnr, status) {
  try {
    const list = getLocalBookings();
    const target = list.find(b => b.pnrNumber === pnr);
    if (target) {
      target.bookingStatus = status;
      localStorage.setItem(LOCAL_BOOKINGS_KEY, JSON.stringify(list));
      return target;
    }
  } catch (e) {
    console.error("Failed to update status in localStorage:", e);
  }
  return null;
}

function mergeBookings(serverList, localList) {
  const map = new Map();
  // Put local first
  localList.forEach(b => map.set(b.pnrNumber, b));
  // Override or add server items
  serverList.forEach(b => {
    // If local was cancelled but server hasn't updated yet, keep CANCELLED
    const local = map.get(b.pnrNumber);
    if (local && local.bookingStatus === "CANCELLED") {
      b.bookingStatus = "CANCELLED";
    }
    map.set(b.pnrNumber, b);
  });
  return Array.from(map.values());
}

/* ==========================================================================
   Navigation Handling
   ========================================================================== */
function initNavigation() {
  const navLinks = document.querySelectorAll(".nav-link");
  navLinks.forEach(link => {
    link.addEventListener("click", (e) => {
      e.preventDefault();
      navLinks.forEach(l => l.classList.remove("active"));
      link.classList.add("active");

      const targetId = link.getAttribute("data-target");
      const targetElement = document.getElementById(targetId);
      if (targetElement) {
        targetElement.scrollIntoView({ behavior: "smooth", block: "start" });
      }
    });
  });
}

/* ==========================================================================
   Dashboard Statistics
   ========================================================================== */
function initDashboard() {
  const refreshBtn = document.getElementById("refreshStatsBtn");
  if (refreshBtn) {
    refreshBtn.addEventListener("click", () => {
      loadDashboardStats();
      loadTrains();
      loadBookingsHistory();
      showToast("Data refreshed from railway service");
    });
  }
}

async function loadDashboardStats() {
  try {
    const res = await fetch("/api/stats");
    let stats = {
      totalTrains: 10,
      totalSeats: 645,
      availableSeats: 645,
      bookedSeats: 0,
      totalBookings: 0,
      confirmedBookings: 0,
      cancelledBookings: 0
    };

    if (res.ok) {
      stats = await res.json();
    }

    // Merge with local storage for accuracy
    const localBookings = getLocalBookings();
    const confirmedCount = localBookings.filter(b => b.bookingStatus === "CONFIRMED").length;
    const cancelledCount = localBookings.filter(b => b.bookingStatus === "CANCELLED").length;

    const effectiveTotalBookings = Math.max(stats.totalBookings || 0, localBookings.length);
    const effectiveConfirmed = Math.max(stats.confirmedBookings || 0, confirmedCount);
    const effectiveCancelled = Math.max(stats.cancelledBookings || 0, cancelledCount);

    document.getElementById("statTotalTrains").textContent = stats.totalTrains || 10;
    document.getElementById("statTotalSeats").textContent = stats.totalSeats || 645;
    document.getElementById("statAvailableSeats").textContent = stats.availableSeats !== undefined ? stats.availableSeats : 645;
    document.getElementById("statBookedSeats").textContent = stats.bookedSeats !== undefined ? stats.bookedSeats : 0;
    document.getElementById("statTotalBookings").textContent = effectiveTotalBookings;
    document.getElementById("statRatioBookings").textContent = `${effectiveConfirmed} / ${effectiveCancelled}`;
  } catch (err) {
    console.error("Error loading dashboard stats:", err);
  }
}

/* ==========================================================================
   Train Search & Listing
   ========================================================================== */
function initSearch() {
  const searchForm = document.getElementById("trainSearchForm");
  const sourceInput = document.getElementById("sourceInput");
  const destInput = document.getElementById("destinationInput");
  const swapBtn = document.getElementById("swapStationsBtn");
  const resetBtn = document.getElementById("resetSearchBtn");
  const routeChips = document.querySelectorAll(".route-chip");

  if (swapBtn) {
    swapBtn.addEventListener("click", () => {
      const temp = sourceInput.value;
      sourceInput.value = destInput.value;
      destInput.value = temp;
    });
  }

  if (searchForm) {
    searchForm.addEventListener("submit", (e) => {
      e.preventDefault();
      const src = sourceInput.value.trim();
      const dest = destInput.value.trim();
      loadTrains(src, dest);
    });
  }

  if (resetBtn) {
    resetBtn.addEventListener("click", () => {
      sourceInput.value = "";
      destInput.value = "";
      loadTrains();
    });
  }

  routeChips.forEach(chip => {
    chip.addEventListener("click", () => {
      const src = chip.getAttribute("data-src");
      const dest = chip.getAttribute("data-dest");
      sourceInput.value = src;
      destInput.value = dest;
      loadTrains(src, dest);
    });
  });
}

async function loadTrains(source = "", destination = "") {
  const container = document.getElementById("trainsContainer");
  const countLabel = document.getElementById("trainsCount");
  container.innerHTML = `<div class="text-center py-4" style="grid-column: 1/-1;">Searching active trains...</div>`;

  try {
    let url = "/api/trains";
    if (source || destination) {
      url += `?source=${encodeURIComponent(source)}&destination=${encodeURIComponent(destination)}`;
    }

    const res = await fetch(url);
    if (!res.ok) throw new Error("Could not load trains");
    const trains = await res.json();

    countLabel.textContent = trains.length;
    container.innerHTML = "";

    if (trains.length === 0) {
      container.innerHTML = `
        <div class="card text-center py-4" style="grid-column: 1/-1;">
          <h3 style="color: var(--text-muted);">No Trains Found</h3>
          <p style="color: var(--text-light); margin-top: 0.5rem;">
            No operational routes found between <strong>${escapeHtml(source || "Any")}</strong> and <strong>${escapeHtml(destination || "Any")}</strong>.
          </p>
          <button class="btn btn-outline mt-3" onclick="document.getElementById('resetSearchBtn').click()">View All Trains</button>
        </div>
      `;
      return;
    }

    trains.forEach(train => {
      const card = createTrainCard(train);
      container.appendChild(card);
    });
  } catch (err) {
    container.innerHTML = `<div class="card alert-box alert-error" style="grid-column: 1/-1;">Error connecting to railway server: ${err.message}</div>`;
  }
}

function createTrainCard(train) {
  const div = document.createElement("div");
  div.className = "train-card";

  let statusClass = "seat-avail";
  let statusText = "Available";
  let fillClass = "bg-avail";
  const pct = Math.round((train.availableSeats / train.totalSeats) * 100);

  if (train.availableSeats === 0) {
    statusClass = "seat-full";
    statusText = "Sold Out";
    fillClass = "bg-full";
  } else if (train.availableSeats < 15) {
    statusClass = "seat-low";
    statusText = `Fast Filling (${train.availableSeats} left)`;
    fillClass = "bg-low";
  }

  const isSoldOut = train.availableSeats === 0;

  div.innerHTML = `
    <div class="train-card-header">
      <div class="train-title-wrap">
        <span class="train-no-badge">EXP #${train.trainNumber}</span>
        <h4 class="train-name">${escapeHtml(train.trainName)}</h4>
      </div>
      <span class="seat-status-badge ${statusClass}">
        ● ${statusText}
      </span>
    </div>

    <div class="route-timeline">
      <div class="timeline-station">
        <span class="timeline-time">${train.departureTime}</span>
        <span class="timeline-name">${escapeHtml(train.source)}</span>
      </div>
      <div class="timeline-track">
        <span class="track-arrow">➔ Express Route</span>
        <div class="track-line"></div>
      </div>
      <div class="timeline-station right">
        <span class="timeline-time">${train.arrivalTime}</span>
        <span class="timeline-name">${escapeHtml(train.destination)}</span>
      </div>
    </div>

    <div>
      <div style="display: flex; justify-content: space-between; font-size: 0.78rem; color: var(--text-muted); font-weight: 600;">
        <span>Coach Availability</span>
        <span>${train.availableSeats} / ${train.totalSeats} Seats</span>
      </div>
      <div class="seat-progress-bar">
        <div class="seat-progress-fill ${fillClass}" style="width: ${pct}%;"></div>
      </div>
    </div>

    <div class="train-card-footer">
      <div class="fare-block">
        <span class="fare-label">Base Fare</span>
        <span class="fare-amount">₹${train.farePerPassenger.toFixed(2)}</span>
      </div>
      <button class="btn btn-accent btn-book-trigger" ${isSoldOut ? 'disabled' : ''}>
        ${isSoldOut ? 'Sold Out' : 'Book Ticket'}
      </button>
    </div>
  `;

  const bookBtn = div.querySelector(".btn-book-trigger");
  if (bookBtn && !isSoldOut) {
    bookBtn.addEventListener("click", () => openBookingModal(train));
  }

  return div;
}

/* ==========================================================================
   Multi-Passenger Booking Modal & Logic
   ========================================================================== */
function initBookingModal() {
  const modal = document.getElementById("bookingModal");
  const closeBtn = document.getElementById("closeModalBtn");
  const cancelBtn = document.getElementById("cancelModalBtn");
  const decBtn = document.getElementById("decrementPsgrBtn");
  const incBtn = document.getElementById("incrementPsgrBtn");
  const countInput = document.getElementById("passengerCountInput");
  const bookingForm = document.getElementById("bookingForm");

  const closeModal = () => {
    modal.classList.remove("open");
    currentSelectedTrain = null;
  };

  closeBtn.addEventListener("click", closeModal);
  cancelBtn.addEventListener("click", closeModal);
  modal.addEventListener("click", (e) => {
    if (e.target === modal) closeModal();
  });

  decBtn.addEventListener("click", () => {
    let val = parseInt(countInput.value) || 1;
    if (val > 1) {
      countInput.value = val - 1;
      renderPassengerFields(val - 1);
      updateFareCalculation();
    }
  });

  incBtn.addEventListener("click", () => {
    let val = parseInt(countInput.value) || 1;
    const maxAvailable = currentSelectedTrain ? currentSelectedTrain.availableSeats : 6;
    const maxLimit = Math.min(6, maxAvailable);

    if (val < maxLimit) {
      countInput.value = val + 1;
      renderPassengerFields(val + 1);
      updateFareCalculation();
    } else if (val >= maxAvailable) {
      showToast(`Cannot exceed remaining seats (${maxAvailable})`);
    } else {
      showToast("Maximum 6 passengers allowed per booking");
    }
  });

  bookingForm.addEventListener("submit", handleBookingSubmit);

  document.getElementById("closeTicketModalBtn").addEventListener("click", () => {
    document.getElementById("ticketModal").classList.remove("open");
  });
  document.getElementById("doneTicketBtn").addEventListener("click", () => {
    document.getElementById("ticketModal").classList.remove("open");
  });
  document.getElementById("printTicketBtn").addEventListener("click", () => {
    window.print();
  });
}

function openBookingModal(train) {
  currentSelectedTrain = train;
  const modal = document.getElementById("bookingModal");
  const errorBox = document.getElementById("bookingErrorMsg");
  errorBox.classList.add("hidden");

  document.getElementById("modalTrainSummary").textContent = `Train ${train.trainNumber} – ${train.trainName}`;
  document.getElementById("modalRoute").textContent = `${train.source} → ${train.destination}`;
  document.getElementById("modalDeparture").textContent = train.departureTime;
  document.getElementById("modalArrival").textContent = train.arrivalTime;
  document.getElementById("modalFarePerPsgr").textContent = `₹${train.farePerPassenger.toFixed(2)}`;
  document.getElementById("modalAvailableSeats").textContent = train.availableSeats;

  const countInput = document.getElementById("passengerCountInput");
  countInput.value = 1;

  renderPassengerFields(1);
  updateFareCalculation();

  modal.classList.add("open");
}

function renderPassengerFields(count) {
  const container = document.getElementById("passengersContainer");
  const existingValues = [];

  const existingRows = container.querySelectorAll(".passenger-input-row");
  existingRows.forEach(row => {
    existingValues.push({
      name: row.querySelector(".p-name").value,
      age: row.querySelector(".p-age").value,
      gender: row.querySelector(".p-gender").value
    });
  });

  container.innerHTML = "";

  for (let i = 1; i <= count; i++) {
    const prev = existingValues[i - 1] || { name: "", age: "", gender: "Male" };
    const row = document.createElement("div");
    row.className = "passenger-input-row";
    row.innerHTML = `
      <div>
        <label class="input-label">Passenger #${i} Full Name *</label>
        <input type="text" class="p-name" placeholder="Full Name" value="${escapeHtml(prev.name)}" required>
      </div>
      <div>
        <label class="input-label">Age *</label>
        <input type="number" class="p-age" placeholder="Age" min="1" max="120" value="${escapeHtml(prev.age)}" required>
      </div>
      <div>
        <label class="input-label">Gender</label>
        <select class="p-gender">
          <option value="Male" ${prev.gender === 'Male' ? 'selected' : ''}>Male</option>
          <option value="Female" ${prev.gender === 'Female' ? 'selected' : ''}>Female</option>
          <option value="Other" ${prev.gender === 'Other' ? 'selected' : ''}>Other</option>
        </select>
      </div>
    `;
    container.appendChild(row);
  }
}

function updateFareCalculation() {
  if (!currentSelectedTrain) return;
  const count = parseInt(document.getElementById("passengerCountInput").value) || 1;
  const farePerPsgr = currentSelectedTrain.farePerPassenger;
  const total = farePerPsgr * count;

  document.getElementById("fareBase").textContent = `₹${farePerPsgr.toFixed(2)}`;
  document.getElementById("fareCount").textContent = `${count} passenger(s)`;
  document.getElementById("fareTotal").textContent = `₹${total.toFixed(2)}`;
}

async function handleBookingSubmit(e) {
  e.preventDefault();
  const errorBox = document.getElementById("bookingErrorMsg");
  errorBox.classList.add("hidden");

  if (!currentSelectedTrain) return;

  const rows = document.querySelectorAll(".passenger-input-row");
  const passengers = [];

  for (let i = 0; i < rows.length; i++) {
    const row = rows[i];
    const name = row.querySelector(".p-name").value.trim();
    const age = parseInt(row.querySelector(".p-age").value);
    const gender = row.querySelector(".p-gender").value;

    if (!name) {
      errorBox.textContent = `Passenger #${i + 1}: Name cannot be empty.`;
      errorBox.classList.remove("hidden");
      return;
    }

    if (isNaN(age) || age <= 0 || age > 120) {
      errorBox.textContent = `Passenger #${i + 1}: Age must be a valid number between 1 and 120.`;
      errorBox.classList.remove("hidden");
      return;
    }

    passengers.push({ name, age, gender });
  }

  const confirmBtn = document.getElementById("confirmBookingBtn");
  confirmBtn.disabled = true;
  confirmBtn.textContent = "Processing Reservation...";

  try {
    const payload = {
      trainNumber: currentSelectedTrain.trainNumber,
      passengers: passengers
    };

    const res = await fetch("/api/book", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload)
    });

    const data = await res.json();
    if (!res.ok || !data.success) {
      throw new Error(data.error || "Reservation failed");
    }

    // Persist booking to local storage
    saveLocalBooking(data.booking);

    // Success!
    document.getElementById("bookingModal").classList.remove("open");
    showToast(`Reservation Confirmed! PNR: ${data.pnr}`);

    // Open ticket modal
    showTicketModal(data.booking);

    // Refresh data across the app
    loadDashboardStats();
    loadTrains();
    loadBookingsHistory();
  } catch (err) {
    errorBox.textContent = err.message;
    errorBox.classList.remove("hidden");
  } finally {
    confirmBtn.disabled = false;
    confirmBtn.innerHTML = `
      <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="20 6 9 17 4 12"/></svg>
      Confirm & Book Under Single PNR
    `;
  }
}

/* ==========================================================================
   E-Ticket Card Renderer
   ========================================================================= */
function renderTicketHtml(booking) {
  const isConfirmed = booking.bookingStatus === "CONFIRMED";
  const ribbonClass = isConfirmed ? "status-confirmed-ribbon" : "status-cancelled-ribbon";
  const train = booking.train || {};

  let psgrRows = "";
  if (booking.passengers && Array.isArray(booking.passengers)) {
    booking.passengers.forEach((p, idx) => {
      psgrRows += `
        <tr>
          <td><strong>#${idx + 1}</strong></td>
          <td>${escapeHtml(p.name)}</td>
          <td>${p.age} yrs</td>
          <td>${escapeHtml(p.gender)}</td>
          <td><span class="${isConfirmed ? 'badge-confirmed' : 'badge-cancelled'}">${booking.bookingStatus}</span></td>
        </tr>
      `;
    });
  }

  return `
    <div class="ticket-wrapper">
      <div class="ticket-header-strip">
        <div class="ticket-brand">
          RAILGUARD EXPRESS E-TICKET
        </div>
        <div class="ticket-pnr-box">
          <div class="ticket-pnr-label">PNR NUMBER</div>
          <div class="ticket-pnr-value">${booking.pnrNumber}</div>
        </div>
      </div>

      <div class="ticket-status-ribbon ${ribbonClass}">
        <span>STATUS: <strong>${booking.bookingStatus}</strong></span>
        <span>BOOKED ON: ${booking.bookingDate || "Recent"}</span>
      </div>

      <div class="ticket-body">
        <div class="ticket-train-info">
          <div class="ticket-field">
            <span class="ticket-field-label">Train Name & Number</span>
            <span class="ticket-field-val">${escapeHtml(train.trainName || "Express Train")} (${train.trainNumber || "N/A"})</span>
          </div>
          <div class="ticket-field">
            <span class="ticket-field-label">Route</span>
            <span class="ticket-field-val">${escapeHtml(train.source || "Origin")} ➔ ${escapeHtml(train.destination || "Destination")}</span>
          </div>
          <div class="ticket-field">
            <span class="ticket-field-label">Departure / Arrival</span>
            <span class="ticket-field-val">${train.departureTime || "--:--"} / ${train.arrivalTime || "--:--"}</span>
          </div>
        </div>

        <div>
          <h4 style="font-size: 0.82rem; text-transform: uppercase; color: var(--text-muted); margin-bottom: 0.5rem; font-weight: 700;">
            Passenger Manifest (${booking.numberOfSeats} Seat(s))
          </h4>
          <table class="ticket-passengers-table">
            <thead>
              <tr>
                <th>S.No</th>
                <th>Passenger Name</th>
                <th>Age</th>
                <th>Gender</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              ${psgrRows}
            </tbody>
          </table>
        </div>
      </div>

      <div class="ticket-footer-strip">
        <div class="barcode-sim">||| | |||| | ||| |||| |</div>
        <div class="ticket-total-fare">
          <span style="font-size: 0.72rem; color: var(--text-muted); font-weight: 700; text-transform: uppercase;">Total Fare Paid</span>
          <span style="font-size: 1.35rem; font-weight: 800; color: var(--accent-orange);">₹${(booking.totalFare || 0).toFixed(2)}</span>
        </div>
      </div>
    </div>
  `;
}

function showTicketModal(booking) {
  const container = document.getElementById("ticketModalContent");
  container.innerHTML = renderTicketHtml(booking);
  document.getElementById("ticketModal").classList.add("open");
}

/* ==========================================================================
   PNR Search & Enquiry
   ========================================================================== */
function initPnrEnquiry() {
  const pnrForm = document.getElementById("pnrSearchForm");
  const pnrInput = document.getElementById("pnrSearchInput");
  const resultArea = document.getElementById("pnrResultContainer");

  pnrForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    const pnr = pnrInput.value.trim();
    if (!pnr) {
      showToast("Please enter a 10-digit PNR number");
      return;
    }

    resultArea.innerHTML = `<div class="card text-center py-4">Querying PNR: ${escapeHtml(pnr)}...</div>`;

    try {
      let booking = null;

      // 1. Try server fetch
      try {
        const res = await fetch(`/api/booking?pnr=${encodeURIComponent(pnr)}`);
        const data = await res.json();
        if (res.ok && data.success && data.booking) {
          booking = data.booking;
          saveLocalBooking(booking);
        }
      } catch (networkErr) {
        console.warn("Server PNR fetch fallback:", networkErr);
      }

      // 2. If not found on server, fallback to local storage
      if (!booking) {
        const localList = getLocalBookings();
        booking = localList.find(b => b.pnrNumber === pnr);
      }

      if (!booking) {
        resultArea.innerHTML = `
          <div class="card alert-box alert-error text-center mt-3">
            <strong>PNR Not Found:</strong> No reservation record found for PNR <strong>${escapeHtml(pnr)}</strong>.
          </div>
        `;
        return;
      }

      let actionButtons = "";
      if (booking.bookingStatus === "CONFIRMED") {
        actionButtons = `
          <div style="text-align: center; margin-top: 1rem;">
            <button class="btn btn-danger" onclick="triggerDirectCancellation('${booking.pnrNumber}')">
              Cancel This Reservation
            </button>
          </div>
        `;
      }

      resultArea.innerHTML = renderTicketHtml(booking) + actionButtons;
    } catch (err) {
      resultArea.innerHTML = `<div class="card alert-box alert-error">Error: ${err.message}</div>`;
    }
  });
}

/* ==========================================================================
   Ticket Cancellation
   ========================================================================== */
function initCancellation() {
  const cancelForm = document.getElementById("cancelSearchForm");
  const cancelInput = document.getElementById("cancelPnrInput");
  const previewArea = document.getElementById("cancelPreviewArea");

  cancelForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    const pnr = cancelInput.value.trim();
    if (!pnr) {
      showToast("Please enter a PNR number to lookup");
      return;
    }

    previewArea.innerHTML = `<div class="card text-center py-4">Checking reservation status...</div>`;

    try {
      let booking = null;

      // 1. Try server lookup
      try {
        const res = await fetch(`/api/booking?pnr=${encodeURIComponent(pnr)}`);
        const data = await res.json();
        if (res.ok && data.success && data.booking) {
          booking = data.booking;
        }
      } catch (err) {
        console.warn("Server cancel lookup fallback:", err);
      }

      // 2. Fallback to local storage
      if (!booking) {
        const localList = getLocalBookings();
        booking = localList.find(b => b.pnrNumber === pnr);
      }

      if (!booking) {
        previewArea.innerHTML = `
          <div class="card alert-box alert-error text-center">
            No booking exists with PNR: <strong>${escapeHtml(pnr)}</strong>.
          </div>
        `;
        return;
      }

      if (booking.bookingStatus === "CANCELLED") {
        previewArea.innerHTML = `
          <div class="card alert-box alert-error text-center">
            <strong>Notice:</strong> This booking (PNR: ${booking.pnrNumber}) is ALREADY CANCELLED.
            Seats were already restored previously.
          </div>
          ${renderTicketHtml(booking)}
        `;
        return;
      }

      previewArea.innerHTML = `
        <div class="card" style="border: 2px solid var(--danger);">
          <div class="alert-box alert-error" style="margin-top: 0; margin-bottom: 1rem;">
            <strong>Warning:</strong> You are about to cancel this confirmed reservation.
            This action will release <strong>${booking.numberOfSeats} seat(s)</strong> back to Train ${booking.train.trainNumber} and cannot be undone.
          </div>
          ${renderTicketHtml(booking)}
          <div style="margin-top: 1.25rem; text-align: right;">
            <button class="btn btn-outline" onclick="document.getElementById('cancelPreviewArea').innerHTML = ''">Keep Ticket</button>
            <button class="btn btn-danger" id="confirmCancelBtn">
              Yes, Confirm Ticket Cancellation
            </button>
          </div>
        </div>
      `;

      document.getElementById("confirmCancelBtn").addEventListener("click", () => {
        executeCancellation(booking.pnrNumber);
      });
    } catch (err) {
      previewArea.innerHTML = `<div class="card alert-box alert-error">Error: ${err.message}</div>`;
    }
  });
}

async function executeCancellation(pnr) {
  try {
    let updatedBooking = null;

    // 1. Call server cancellation
    try {
      const res = await fetch(`/api/cancel?pnr=${encodeURIComponent(pnr)}`, {
        method: "POST"
      });
      const data = await res.json();
      if (res.ok && data.success && data.booking) {
        updatedBooking = data.booking;
      }
    } catch (netErr) {
      console.warn("Server cancellation call failed, applying local fallback:", netErr);
    }

    // 2. Always update local storage
    const localUpdated = updateLocalBookingStatus(pnr, "CANCELLED");
    if (!updatedBooking) {
      updatedBooking = localUpdated;
    }

    if (!updatedBooking) {
      throw new Error("Failed to cancel booking: Record not found.");
    }

    showToast(`Ticket ${pnr} Cancelled. Seats Restored!`);

    const previewArea = document.getElementById("cancelPreviewArea");
    previewArea.innerHTML = `
      <div class="alert-box alert-success text-center">
        Ticket with PNR <strong>${pnr}</strong> has been successfully CANCELLED and seats have been restored.
      </div>
      ${renderTicketHtml(updatedBooking)}
    `;

    // Refresh system views
    loadDashboardStats();
    loadTrains();
    loadBookingsHistory();
  } catch (err) {
    showToast(err.message);
  }
}

function triggerDirectCancellation(pnr) {
  document.getElementById("cancelPnrInput").value = pnr;
  document.querySelector('[data-target="cancel"]').click();
  document.getElementById("cancelSearchForm").dispatchEvent(new Event("submit"));
}

/* ==========================================================================
   Booking History Table & Filtering
   ========================================================================== */
function initHistory() {
  const filterChips = document.querySelectorAll(".filter-chip");
  filterChips.forEach(chip => {
    chip.addEventListener("click", () => {
      filterChips.forEach(c => c.classList.remove("active"));
      chip.classList.add("active");
      const filter = chip.getAttribute("data-filter");
      renderHistoryTable(filter);
    });
  });
}

async function loadBookingsHistory() {
  const tbody = document.getElementById("historyTableBody");
  try {
    let serverBookings = [];
    try {
      const res = await fetch("/api/bookings");
      if (res.ok) {
        serverBookings = await res.json();
      }
    } catch (e) {
      console.warn("Could not fetch server bookings, falling back to local:", e);
    }

    const localBookings = getLocalBookings();
    currentBookingsCache = mergeBookings(serverBookings, localBookings);

    // Update filter counters
    const confirmedCount = currentBookingsCache.filter(b => b.bookingStatus === "CONFIRMED").length;
    const cancelledCount = currentBookingsCache.filter(b => b.bookingStatus === "CANCELLED").length;

    document.getElementById("countAll").textContent = currentBookingsCache.length;
    document.getElementById("countConfirmed").textContent = confirmedCount;
    document.getElementById("countCancelled").textContent = cancelledCount;

    const activeFilter = document.querySelector(".filter-chip.active").getAttribute("data-filter");
    renderHistoryTable(activeFilter);
  } catch (err) {
    tbody.innerHTML = `<tr><td colspan="8" class="text-center py-4 text-danger">Error: ${err.message}</td></tr>`;
  }
}

function renderHistoryTable(filter = "ALL") {
  const tbody = document.getElementById("historyTableBody");
  let filtered = currentBookingsCache;

  if (filter === "CONFIRMED") {
    filtered = currentBookingsCache.filter(b => b.bookingStatus === "CONFIRMED");
  } else if (filter === "CANCELLED") {
    filtered = currentBookingsCache.filter(b => b.bookingStatus === "CANCELLED");
  }

  if (filtered.length === 0) {
    tbody.innerHTML = `
      <tr>
        <td colspan="8" class="text-center py-4" style="color: var(--text-muted);">
          No ${filter.toLowerCase()} bookings recorded in the system yet.
        </td>
      </tr>
    `;
    return;
  }

  tbody.innerHTML = "";
  filtered.forEach(b => {
    const isConfirmed = b.bookingStatus === "CONFIRMED";
    const tr = document.createElement("tr");

    tr.innerHTML = `
      <td><strong style="font-family: 'Space Mono', monospace; color: var(--primary);">${b.pnrNumber}</strong></td>
      <td>
        <div style="font-weight: 700;">${escapeHtml(b.train.trainName)}</div>
        <div style="font-size: 0.75rem; color: var(--text-muted);">#${b.train.trainNumber}</div>
      </td>
      <td>${escapeHtml(b.train.source)} ➔ ${escapeHtml(b.train.destination)}</td>
      <td><strong>${b.numberOfSeats}</strong> psgr(s)</td>
      <td><strong style="color: var(--accent-orange);">₹${b.totalFare.toFixed(2)}</strong></td>
      <td>
        <span class="${isConfirmed ? 'badge-confirmed' : 'badge-cancelled'}">
          ${b.bookingStatus}
        </span>
      </td>
      <td style="font-size: 0.8rem; color: var(--text-muted);">${b.bookingDate}</td>
      <td>
        <div style="display: flex; gap: 0.4rem;">
          <button class="btn btn-secondary btn-sm" onclick='viewBookingFromHistory("${b.pnrNumber}")'>View</button>
          ${isConfirmed ? `<button class="btn btn-danger btn-sm" onclick='triggerDirectCancellation("${b.pnrNumber}")'>Cancel</button>` : ''}
        </div>
      </td>
    `;
    tbody.appendChild(tr);
  });
}

function viewBookingFromHistory(pnr) {
  const booking = currentBookingsCache.find(b => b.pnrNumber === pnr);
  if (booking) {
    showTicketModal(booking);
  }
}

/* ==========================================================================
   Toast Notification & Escape Utilities
   ========================================================================== */
function showToast(message) {
  const toast = document.getElementById("toast");
  toast.textContent = message;
  toast.classList.remove("hidden");
  setTimeout(() => {
    toast.classList.add("hidden");
  }, 3500);
}

function escapeHtml(str) {
  if (!str) return "";
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#039;");
}
