// Unified Serverless API Router for RailGuard on Vercel
// All endpoints share the exact same state in the same container.

const INITIAL_TRAINS = [
  { trainNumber: "12011", trainName: "Kalka Shatabdi Express", source: "Delhi", destination: "Chandigarh", departureTime: "07:40", arrivalTime: "11:05", farePerPassenger: 650.0, totalSeats: 75, availableSeats: 75 },
  { trainNumber: "12012", trainName: "Kalka Shatabdi Express", source: "Chandigarh", destination: "Delhi", departureTime: "18:23", arrivalTime: "21:55", farePerPassenger: 650.0, totalSeats: 75, availableSeats: 75 },
  { trainNumber: "12004", trainName: "Lucknow Shatabdi Express", source: "Delhi", destination: "Lucknow", departureTime: "06:10", arrivalTime: "12:40", farePerPassenger: 850.0, totalSeats: 60, availableSeats: 60 },
  { trainNumber: "12003", trainName: "Lucknow Shatabdi Express", source: "Lucknow", destination: "Delhi", departureTime: "15:30", arrivalTime: "22:15", farePerPassenger: 850.0, totalSeats: 60, availableSeats: 60 },
  { trainNumber: "12056", trainName: "Jan Shatabdi Express", source: "Chandigarh", destination: "Amritsar", departureTime: "06:50", arrivalTime: "11:05", farePerPassenger: 420.0, totalSeats: 50, availableSeats: 50 },
  { trainNumber: "12055", trainName: "Jan Shatabdi Express", source: "Amritsar", destination: "Chandigarh", departureTime: "15:15", arrivalTime: "19:35", farePerPassenger: 420.0, totalSeats: 50, availableSeats: 50 },
  { trainNumber: "12414", trainName: "Pooja Superfast Express", source: "Delhi", destination: "Jaipur", departureTime: "04:30", arrivalTime: "09:40", farePerPassenger: 510.0, totalSeats: 80, availableSeats: 80 },
  { trainNumber: "12413", trainName: "Pooja Superfast Express", source: "Jaipur", destination: "Delhi", departureTime: "16:10", arrivalTime: "21:30", farePerPassenger: 510.0, totalSeats: 80, availableSeats: 80 },
  { trainNumber: "12460", trainName: "Amritsar Intercity", source: "Amritsar", destination: "Delhi", departureTime: "06:15", arrivalTime: "14:15", farePerPassenger: 490.0, totalSeats: 70, availableSeats: 70 },
  { trainNumber: "22436", trainName: "Vande Bharat Express", source: "Delhi", destination: "Varanasi", departureTime: "06:00", arrivalTime: "14:00", farePerPassenger: 1450.0, totalSeats: 45, availableSeats: 45 }
];

let trains = JSON.parse(JSON.stringify(INITIAL_TRAINS));
let bookings = [];

function generatePNR() {
  let pnr;
  do {
    const prefix = 60 + Math.floor(Math.random() * 30);
    const suffix = 10000000 + Math.floor(Math.random() * 90000000);
    pnr = `${prefix}${suffix}`;
  } while (bookings.some(b => b.pnrNumber === pnr));
  return pnr;
}

module.exports = async (req, res) => {
  // Global CORS
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');

  if (req.method === 'OPTIONS') {
    return res.status(204).end();
  }

  // Parse path and query
  const parsedUrl = new URL(req.url, `http://${req.headers.host || 'localhost'}`);
  const pathname = parsedUrl.pathname.replace(/\/$/, ''); // Remove trailing slash
  const query = Object.fromEntries(parsedUrl.searchParams.entries());

  // 1. GET /api/stats
  if (pathname === '/api/stats') {
    let totalSeats = 0;
    let availableSeats = 0;
    trains.forEach(t => {
      totalSeats += t.totalSeats;
      availableSeats += t.availableSeats;
    });

    const totalBookings = bookings.length;
    const confirmedBookings = bookings.filter(b => b.bookingStatus === 'CONFIRMED').length;
    const cancelledBookings = bookings.filter(b => b.bookingStatus === 'CANCELLED').length;

    return res.status(200).json({
      totalTrains: trains.length,
      totalSeats,
      availableSeats,
      bookedSeats: totalSeats - availableSeats,
      totalBookings,
      confirmedBookings,
      cancelledBookings
    });
  }

  // 2. GET /api/trains
  if (pathname === '/api/trains') {
    const src = (query.source || '').trim().toLowerCase();
    const dest = (query.destination || '').trim().toLowerCase();

    let results = trains;
    if (src || dest) {
      results = trains.filter(t => {
        const matchSrc = !src || t.source.toLowerCase().includes(src);
        const matchDest = !dest || t.destination.toLowerCase().includes(dest);
        return matchSrc && matchDest;
      });
    }
    return res.status(200).json(results);
  }

  // 3. POST /api/book
  if (pathname === '/api/book') {
    if (req.method !== 'POST') {
      return res.status(405).json({ success: false, error: 'Method not allowed' });
    }

    try {
      let body = req.body;
      if (typeof body === 'string') {
        try { body = JSON.parse(body); } catch (e) {}
      }

      const { trainNumber, passengers } = body || {};

      if (!trainNumber) {
        return res.status(400).json({ success: false, error: 'Train number is required.' });
      }

      if (!passengers || !Array.isArray(passengers) || passengers.length === 0) {
        return res.status(400).json({ success: false, error: 'At least one passenger must be provided.' });
      }

      const train = trains.find(t => t.trainNumber === String(trainNumber).trim());
      if (!train) {
        return res.status(404).json({ success: false, error: `Train number ${trainNumber} not found.` });
      }

      for (let i = 0; i < passengers.length; i++) {
        const p = passengers[i];
        if (!p.name || !p.name.trim()) {
          return res.status(400).json({ success: false, error: `Passenger #${i + 1} name cannot be blank.` });
        }
        const age = parseInt(p.age);
        if (isNaN(age) || age <= 0 || age > 120) {
          return res.status(400).json({ success: false, error: `Passenger #${i + 1} age must be between 1 and 120.` });
        }
      }

      const requestedSeats = passengers.length;
      if (requestedSeats > train.availableSeats) {
        return res.status(400).json({
          success: false,
          error: `Insufficient seats available! Requested: ${requestedSeats}, Available: ${train.availableSeats}.`
        });
      }

      train.availableSeats -= requestedSeats;

      const totalFare = train.farePerPassenger * requestedSeats;
      const pnr = generatePNR();
      const now = new Date();
      const dateStr = now.toISOString().replace('T', ' ').substring(0, 16);

      const booking = {
        pnrNumber: pnr,
        bookingStatus: 'CONFIRMED',
        bookingDate: dateStr,
        numberOfSeats: requestedSeats,
        totalFare,
        train: { ...train },
        passengers: passengers.map(p => ({
          name: p.name.trim(),
          age: parseInt(p.age),
          gender: p.gender || 'Other'
        }))
      };

      bookings.unshift(booking);

      return res.status(200).json({
        success: true,
        message: 'Ticket booked successfully!',
        pnr,
        booking
      });
    } catch (err) {
      return res.status(500).json({ success: false, error: err.message || 'Booking processing error' });
    }
  }

  // 4. GET /api/booking?pnr=...
  if (pathname === '/api/booking') {
    const pnr = (query.pnr || '').trim();
    if (!pnr) {
      return res.status(400).json({ success: false, error: 'PNR parameter is required.' });
    }

    const booking = bookings.find(b => b.pnrNumber === pnr);
    if (!booking) {
      return res.status(404).json({ success: false, error: `No booking found for PNR: ${pnr}` });
    }

    return res.status(200).json({ success: true, booking });
  }

  // 5. POST /api/cancel
  if (pathname === '/api/cancel') {
    let pnr = (query.pnr || '').trim();
    if (!pnr && req.body) {
      let b = req.body;
      if (typeof b === 'string') {
        try { b = JSON.parse(b); } catch (e) {}
      }
      pnr = (b.pnr || '').trim();
    }

    if (!pnr) {
      return res.status(400).json({ success: false, error: 'PNR is required for cancellation.' });
    }

    const booking = bookings.find(b => b.pnrNumber === pnr);
    if (!booking) {
      return res.status(404).json({ success: false, error: `No booking found for PNR: ${pnr}` });
    }

    if (booking.bookingStatus === 'CANCELLED') {
      return res.status(400).json({ success: false, error: `Booking with PNR ${pnr} is already CANCELLED.` });
    }

    booking.bookingStatus = 'CANCELLED';

    const train = trains.find(t => t.trainNumber === booking.train.trainNumber);
    if (train) {
      train.availableSeats = Math.min(train.totalSeats, train.availableSeats + booking.numberOfSeats);
    }

    return res.status(200).json({
      success: true,
      message: `Ticket with PNR ${pnr} has been successfully CANCELLED and seats have been restored.`,
      booking
    });
  }

  // 6. GET /api/bookings
  if (pathname === '/api/bookings') {
    return res.status(200).json(bookings);
  }

  // 404 for unhandled API
  return res.status(404).json({ error: `Not found: ${pathname}` });
};
