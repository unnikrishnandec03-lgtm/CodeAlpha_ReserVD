import express from 'express';
import { execFile } from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { promisify } from 'node:util';
import { createServer as createViteServer } from 'vite';

const execFileAsync = promisify(execFile);
const __dirname = path.dirname(fileURLToPath(import.meta.url));
const HOTEL_JAVA_DIR = path.resolve(__dirname, 'java', 'task4-hotel-reservation-system');
const HOTEL_OUT_DIR = path.join(HOTEL_JAVA_DIR, 'out');
const DATA_DIR = path.join(os.tmpdir(), 'codealpha-hotel-reservation');

fs.mkdirSync(DATA_DIR, { recursive: true });
const HOTEL_STATE_FILE = path.join(DATA_DIR, 'hotel_bookings.txt');

async function ensureCompiled(): Promise<void> {
  const mainClassFile = path.join(HOTEL_OUT_DIR, 'HotelReservationSystem.class');
  if (!fs.existsSync(mainClassFile)) {
    fs.mkdirSync(HOTEL_OUT_DIR, { recursive: true });
    const javaFiles = fs
      .readdirSync(HOTEL_JAVA_DIR)
      .filter((f) => f.endsWith('.java'))
      .map((f) => path.join(HOTEL_JAVA_DIR, f));
    await execFileAsync('javac', ['-d', HOTEL_OUT_DIR, ...javaFiles], { cwd: HOTEL_JAVA_DIR });
  }
}

async function callHotelJava(args: string[]) {
  await ensureCompiled();
  try {
    const { stdout } = await execFileAsync(
      'java',
      ['-cp', HOTEL_OUT_DIR, 'HotelReservationSystem', '--api', HOTEL_STATE_FILE, ...args],
      { timeout: 10000, maxBuffer: 1024 * 1024 }
    );
    return JSON.parse(stdout.trim());
  } catch (err: unknown) {
    const e = err as { stdout?: string; stderr?: string; message?: string };
    if (e.stdout) {
      try {
        const parsed = JSON.parse(e.stdout.trim());
        if (parsed?.error) {
          throw new Error(parsed.error);
        }
      } catch (inner) {
        if (inner instanceof Error && inner.message && !inner.message.includes('JSON')) {
          throw inner;
        }
      }
    }
    throw new Error(e.stderr || e.message || 'Java execution error');
  }
}

async function startServer() {
  await ensureCompiled();

  const app = express();
  app.use(express.json({ limit: '256kb' }));

  // Block any direct HTTP access to Java source files
  app.use('/java', (_req, res) => {
    res.status(403).json({ error: 'Source access disabled' });
  });

  app.get('/api/hotel', async (_req, res) => {
    try {
      res.json(await callHotelJava(['list']));
    } catch (e) {
      res.status(400).json({ error: e instanceof Error ? e.message : 'Failed to load hotel data' });
    }
  });

  app.post('/api/hotel/search', async (req, res) => {
    try {
      const category = String(req.body?.category ?? 'ALL').trim();
      const checkIn = String(req.body?.checkIn ?? '').trim();
      const checkOut = String(req.body?.checkOut ?? '').trim();
      res.json(await callHotelJava(['search', category, checkIn, checkOut]));
    } catch (e) {
      res.status(400).json({ error: e instanceof Error ? e.message : 'Room search failed' });
    }
  });

  app.post('/api/hotel/book', async (req, res) => {
    try {
      const guestName = String(req.body?.guestName ?? '').trim();
      const guestEmail = String(req.body?.guestEmail ?? '').trim();
      const roomNumber = String(req.body?.roomNumber ?? '').trim();
      const checkIn = String(req.body?.checkIn ?? '').trim();
      const checkOut = String(req.body?.checkOut ?? '').trim();
      const cardNumber = String(req.body?.cardNumber ?? '').trim();
      res.json(
        await callHotelJava(['book', guestName, guestEmail, roomNumber, checkIn, checkOut, cardNumber])
      );
    } catch (e) {
      res.status(400).json({ error: e instanceof Error ? e.message : 'Booking failed' });
    }
  });

  app.post('/api/hotel/cancel', async (req, res) => {
    try {
      const bookingId = String(req.body?.bookingId ?? '').trim();
      res.json(await callHotelJava(['cancel', bookingId]));
    } catch (e) {
      res.status(400).json({ error: e instanceof Error ? e.message : 'Cancellation failed' });
    }
  });

  app.post('/api/hotel/add-room', async (req, res) => {
    try {
      const roomNumber = String(req.body?.roomNumber ?? '').trim();
      const category = String(req.body?.category ?? 'STANDARD').trim();
      res.json(await callHotelJava(['add-room', roomNumber, category]));
    } catch (e) {
      res.status(400).json({ error: e instanceof Error ? e.message : 'Failed to add room' });
    }
  });

  app.post('/api/hotel/toggle-room', async (req, res) => {
    try {
      const roomNumber = String(req.body?.roomNumber ?? '').trim();
      res.json(await callHotelJava(['toggle-room', roomNumber]));
    } catch (e) {
      res.status(400).json({ error: e instanceof Error ? e.message : 'Failed to update room' });
    }
  });

  app.post('/api/hotel/reset', async (_req, res) => {
    try {
      res.json(await callHotelJava(['reset']));
    } catch (e) {
      res.status(400).json({ error: e instanceof Error ? e.message : 'Reset failed' });
    }
  });

  if (process.env.NODE_ENV !== 'production') {
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.resolve(__dirname, 'dist');
    app.use(express.static(distPath));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distPath, 'index.html'));
    });
  }

  app.listen(3000, '0.0.0.0', () => {
    console.log('Hotel Reservation System listening on http://0.0.0.0:3000');
  });
}

startServer();
