import { useCallback, useEffect, useState } from 'react';
import { Calendar, CreditCard, Eye, Plus, RotateCcw, Search, X, XCircle } from 'lucide-react';

interface RoomInfo {
  roomNumber: number;
  category: 'STANDARD' | 'DELUXE' | 'SUITE';
  nightlyRate: number;
  amenities: string;
  available: boolean;
}

interface BookingRecord {
  bookingId: string;
  guestName: string;
  guestEmail: string;
  roomNumber: number;
  category: 'STANDARD' | 'DELUXE' | 'SUITE';
  checkIn: string;
  checkOut: string;
  nights: number;
  subtotal: number;
  tax: number;
  totalAmount: number;
  paymentReceipt: string;
  status: 'CONFIRMED' | 'CANCELLED';
}

interface HotelState {
  message: string;
  taxRate: number;
  lastRefund: number | null;
  allRooms: RoomInfo[];
  rooms: RoomInfo[];
  bookings: BookingRecord[];
}

function defaultDateOffset(days: number): string {
  const d = new Date();
  d.setDate(d.getDate() + days);
  return d.toISOString().slice(0, 10);
}

export function HotelReservationApp() {
  const [data, setData] = useState<HotelState | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [category, setCategory] = useState('ALL');
  const [checkIn, setCheckIn] = useState(defaultDateOffset(2));
  const [checkOut, setCheckOut] = useState(defaultDateOffset(5));

  const [selectedRoom, setSelectedRoom] = useState<RoomInfo | null>(null);
  const [guestName, setGuestName] = useState('');
  const [guestEmail, setGuestEmail] = useState('');
  const [cardNumber, setCardNumber] = useState('4111111111114242');

  const [detailBooking, setDetailBooking] = useState<BookingRecord | null>(null);
  const [showRoomManager, setShowRoomManager] = useState(false);
  const [newRoomNum, setNewRoomNum] = useState('');
  const [newRoomCat, setNewRoomCat] = useState<'STANDARD' | 'DELUXE' | 'SUITE'>('DELUXE');

  const loadHotel = useCallback(async () => {
    try {
      const res = await fetch('/api/hotel');
      const json = await res.json();
      if (!res.ok) throw new Error(json.error || 'Failed to load hotel data');
      setData(json);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load hotel data');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    document.title = 'Hotel Reservation System';
    loadHotel();
  }, [loadHotel]);

  const callAction = async (url: string, body?: Record<string, unknown>) => {
    setBusy(true);
    setError(null);
    try {
      const res = await fetch(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: body ? JSON.stringify(body) : undefined,
      });
      const json = await res.json();
      if (!res.ok) throw new Error(json.error || 'Operation failed');
      setData(json);
      setNotice(json.message || null);
      if (detailBooking) {
        const updated = (json.bookings as BookingRecord[]).find(
          (b) => b.bookingId === detailBooking.bookingId
        );
        if (updated) setDetailBooking(updated);
      }
      return json as HotelState;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Operation failed');
      return null;
    } finally {
      setBusy(false);
    }
  };

  const handleSearch = async (e: React.FormEvent) => {
    e.preventDefault();
    setSelectedRoom(null);
    await callAction('/api/hotel/search', { category, checkIn, checkOut });
  };

  const handleBook = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedRoom) return;
    const res = await callAction('/api/hotel/book', {
      guestName,
      guestEmail,
      roomNumber: selectedRoom.roomNumber,
      checkIn,
      checkOut,
      cardNumber,
    });
    if (res) {
      setGuestName('');
      setGuestEmail('');
      setSelectedRoom(null);
      if (res.bookings[0]) {
        setDetailBooking(res.bookings[0]);
      }
    }
  };

  const handleAddRoom = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newRoomNum.trim()) return;
    const res = await callAction('/api/hotel/add-room', {
      roomNumber: newRoomNum.trim(),
      category: newRoomCat,
    });
    if (res) {
      setNewRoomNum('');
    }
  };

  const nightsCount = Math.max(
    1,
    Math.round(
      (new Date(checkOut).getTime() - new Date(checkIn).getTime()) / (1000 * 60 * 60 * 24)
    ) || 1
  );

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 flex flex-col">
      <header className="bg-white border-b border-slate-200 px-6 h-16 flex items-center justify-between gap-6">
        <span className="text-base font-bold tracking-tight text-slate-900 whitespace-nowrap shrink-0">
          Hotel Reservation System
        </span>

        <div className="flex items-center gap-2 shrink-0">
          <button
            type="button"
            onClick={() => setShowRoomManager((v) => !v)}
            className="px-3 py-2 text-xs font-medium text-slate-700 bg-white border border-slate-200 hover:bg-slate-50 rounded-md whitespace-nowrap shrink-0"
          >
            {showRoomManager ? 'Hide Room Manager' : 'Manage Rooms'}
          </button>
          <button
            type="button"
            disabled={busy}
            onClick={() => {
              setDetailBooking(null);
              callAction('/api/hotel/reset');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-2 text-xs font-medium text-white bg-slate-900 hover:bg-slate-800 rounded-md whitespace-nowrap shrink-0"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            Reset Data
          </button>
        </div>
      </header>

      {loading ? (
        <main className="max-w-5xl w-full mx-auto px-6 py-8 space-y-4">
          <div className="h-24 bg-white border border-slate-200 rounded-lg animate-pulse" />
          <div className="h-64 bg-white border border-slate-200 rounded-lg animate-pulse" />
        </main>
      ) : (
        <main className="max-w-5xl w-full mx-auto px-6 py-8 space-y-6">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Room Search &amp; Reservations</h1>
            <p className="text-sm text-slate-600 mt-1">
              Search available Standard, Deluxe, and Suite rooms, complete simulated payment, inspect booking receipts, and manage rooms.
            </p>
          </div>

          {error && (
            <div className="px-4 py-3 text-sm text-red-700 bg-red-50 border border-red-200 rounded-lg">
              {error}
            </div>
          )}
          {notice && !error && (
            <div className="px-4 py-3 text-sm text-slate-700 bg-white border border-slate-200 rounded-lg">
              {notice}
            </div>
          )}

          {/* Room Management Panel */}
          {showRoomManager && data && (
            <section className="bg-white border border-slate-200 rounded-lg p-5 space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-4">
                <div>
                  <h2 className="text-sm font-semibold text-slate-900">Hotel Room Inventory Manager</h2>
                  <p className="text-xs text-slate-500 mt-0.5">
                    Add rooms or toggle availability between Active and Maintenance (persisted via File I/O).
                  </p>
                </div>
                <form onSubmit={handleAddRoom} className="flex items-center gap-2">
                  <input
                    type="number"
                    min="100"
                    max="999"
                    value={newRoomNum}
                    onChange={(e) => setNewRoomNum(e.target.value)}
                    placeholder="Room #"
                    className="w-24 px-2.5 py-1.5 text-xs font-mono border border-slate-200 rounded-md"
                  />
                  <select
                    value={newRoomCat}
                    onChange={(e) => setNewRoomCat(e.target.value as 'STANDARD' | 'DELUXE' | 'SUITE')}
                    className="px-2.5 py-1.5 text-xs border border-slate-200 rounded-md bg-white"
                  >
                    <option value="STANDARD">STANDARD</option>
                    <option value="DELUXE">DELUXE</option>
                    <option value="SUITE">SUITE</option>
                  </select>
                  <button
                    type="submit"
                    disabled={busy || !newRoomNum.trim()}
                    className="inline-flex items-center gap-1 px-3 py-1.5 text-xs font-medium text-white bg-slate-900 hover:bg-slate-800 rounded-md whitespace-nowrap"
                  >
                    <Plus className="w-3.5 h-3.5" />
                    Add Room
                  </button>
                </form>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-3">
                {data.allRooms.map((r) => (
                  <div
                    key={r.roomNumber}
                    className="border border-slate-200 rounded-md p-3 flex items-center justify-between gap-2"
                  >
                    <div>
                      <div className="text-sm font-semibold text-slate-900">
                        Room {r.roomNumber} · {r.category}
                      </div>
                      <div className="text-xs text-slate-500 font-mono">${r.nightlyRate.toFixed(2)}/nt</div>
                    </div>
                    <button
                      type="button"
                      disabled={busy}
                      onClick={() => callAction('/api/hotel/toggle-room', { roomNumber: r.roomNumber })}
                      className={`px-2.5 py-1 text-xs font-medium rounded ${
                        r.available
                          ? 'bg-emerald-50 text-emerald-700 hover:bg-emerald-100'
                          : 'bg-amber-50 text-amber-800 hover:bg-amber-100'
                      }`}
                    >
                      {r.available ? 'Available' : 'Maintenance'}
                    </button>
                  </div>
                ))}
              </div>
            </section>
          )}

          {/* Search Form */}
          <form
            onSubmit={handleSearch}
            className="bg-white border border-slate-200 rounded-lg p-5 grid grid-cols-1 sm:grid-cols-4 gap-4 items-end"
          >
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Room Category</label>
              <select
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="w-full px-3 py-2 text-sm bg-white border border-slate-200 rounded-md"
              >
                <option value="ALL">All Categories</option>
                <option value="STANDARD">Standard ($120/night)</option>
                <option value="DELUXE">Deluxe ($210/night)</option>
                <option value="SUITE">Suite ($380/night)</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Check-in</label>
              <input
                type="date"
                value={checkIn}
                onChange={(e) => setCheckIn(e.target.value)}
                className="w-full px-3 py-2 text-sm font-mono bg-white border border-slate-200 rounded-md"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Check-out</label>
              <input
                type="date"
                value={checkOut}
                onChange={(e) => setCheckOut(e.target.value)}
                className="w-full px-3 py-2 text-sm font-mono bg-white border border-slate-200 rounded-md"
              />
            </div>
            <button
              type="submit"
              disabled={busy}
              className="inline-flex items-center justify-center gap-1.5 px-4 py-2 text-sm font-medium text-white bg-slate-900 hover:bg-slate-800 disabled:opacity-50 rounded-md whitespace-nowrap"
            >
              <Search className="w-4 h-4" />
              Search Rooms
            </button>
          </form>

          {/* Available Rooms & Booking Form */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 items-start">
            <section className="lg:col-span-2 bg-white border border-slate-200 rounded-lg overflow-hidden">
              <div className="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between">
                <h2 className="text-sm font-semibold text-slate-900">
                  Available Rooms ({data?.rooms.length ?? 0})
                </h2>
                <span className="text-xs text-slate-500 font-mono">
                  {checkIn} → {checkOut} ({nightsCount} night{nightsCount > 1 ? 's' : ''})
                </span>
              </div>
              {!data || data.rooms.length === 0 ? (
                <div className="p-8 text-center text-sm text-slate-500">
                  No rooms available for the selected category and dates.
                </div>
              ) : (
                <div className="divide-y divide-slate-100">
                  {data.rooms.map((room) => {
                    const isSelected = selectedRoom?.roomNumber === room.roomNumber;
                    return (
                      <div
                        key={room.roomNumber}
                        className={`p-4 flex flex-wrap items-center justify-between gap-4 ${
                          isSelected ? 'bg-slate-50' : 'hover:bg-slate-50'
                        }`}
                      >
                        <div>
                          <div className="flex items-center gap-2">
                            <span className="text-sm font-semibold text-slate-900">
                              Room {room.roomNumber}
                            </span>
                            <span aria-hidden="true" className="text-slate-300">·</span>
                            <span className="text-xs font-medium text-slate-600">{room.category}</span>
                          </div>
                          <p className="text-xs text-slate-500 mt-1">{room.amenities}</p>
                        </div>
                        <div className="flex items-center gap-4">
                          <div className="text-right">
                            <div className="text-sm font-bold font-mono tabular-nums text-slate-900">
                              ${room.nightlyRate.toFixed(2)}
                            </div>
                            <div className="text-[11px] text-slate-500">per night</div>
                          </div>
                          <button
                            type="button"
                            onClick={() => setSelectedRoom(room)}
                            className={`px-3.5 py-2 text-xs font-medium rounded-md whitespace-nowrap shrink-0 ${
                              isSelected
                                ? 'bg-slate-900 text-white'
                                : 'bg-slate-100 text-slate-800 hover:bg-slate-200'
                            }`}
                          >
                            {isSelected ? 'Selected' : 'Book Room'}
                          </button>
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </section>

            {/* Payment Simulation Form */}
            <section className="bg-white border border-slate-200 rounded-lg p-5 space-y-4">
              <div className="flex items-center gap-2 text-sm font-semibold text-slate-900">
                <CreditCard className="w-4 h-4 text-slate-600" />
                Reservation &amp; Payment
              </div>

              {!selectedRoom ? (
                <div className="text-sm text-slate-500 py-6 text-center">
                  Select an available room from the list to begin booking.
                </div>
              ) : (
                <form onSubmit={handleBook} className="space-y-3">
                  <div className="p-3 bg-slate-50 border border-slate-200 rounded-md text-xs space-y-1">
                    <div className="font-semibold text-slate-900">
                      Room {selectedRoom.roomNumber} · {selectedRoom.category}
                    </div>
                    <div className="text-slate-600 flex items-center gap-1.5">
                      <Calendar className="w-3.5 h-3.5" />
                      {checkIn} to {checkOut} ({nightsCount} nights)
                    </div>
                    <div className="pt-1 font-mono tabular-nums text-slate-800">
                      Subtotal: ${(selectedRoom.nightlyRate * nightsCount).toFixed(2)} + 12% tax ={' '}
                      <strong>${(selectedRoom.nightlyRate * nightsCount * 1.12).toFixed(2)}</strong>
                    </div>
                  </div>

                  <div>
                    <label className="block text-xs font-medium text-slate-600 mb-1">Guest Name</label>
                    <input
                      type="text"
                      required
                      value={guestName}
                      onChange={(e) => setGuestName(e.target.value)}
                      placeholder="Full name"
                      className="w-full px-3 py-2 text-sm bg-white border border-slate-200 rounded-md"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium text-slate-600 mb-1">Guest Email</label>
                    <input
                      type="email"
                      value={guestEmail}
                      onChange={(e) => setGuestEmail(e.target.value)}
                      placeholder="guest@example.com"
                      className="w-full px-3 py-2 text-sm bg-white border border-slate-200 rounded-md"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium text-slate-600 mb-1">
                      Card Number (Simulated)
                    </label>
                    <input
                      type="text"
                      required
                      value={cardNumber}
                      onChange={(e) => setCardNumber(e.target.value)}
                      className="w-full px-3 py-2 text-sm font-mono bg-white border border-slate-200 rounded-md"
                    />
                  </div>
                  <button
                    type="submit"
                    disabled={busy}
                    className="w-full py-2.5 px-4 text-sm font-medium text-white bg-slate-900 hover:bg-slate-800 disabled:opacity-50 rounded-md"
                  >
                    {busy ? 'Processing Payment...' : 'Confirm & Pay'}
                  </button>
                </form>
              )}
            </section>
          </div>

          {/* Booking Details View Card */}
          {detailBooking && (
            <section className="bg-white border border-slate-300 rounded-lg p-5 space-y-4">
              <div className="flex items-center justify-between border-b border-slate-200 pb-3">
                <div>
                  <div className="text-xs font-mono text-slate-500">
                    Booking Details · {detailBooking.bookingId}
                  </div>
                  <h2 className="text-base font-bold text-slate-900 mt-0.5">
                    {detailBooking.guestName} — Room {detailBooking.roomNumber} ({detailBooking.category})
                  </h2>
                </div>
                <button
                  type="button"
                  onClick={() => setDetailBooking(null)}
                  className="p-1.5 text-slate-400 hover:text-slate-700"
                  aria-label="Close booking details"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 text-sm">
                <div>
                  <div className="text-xs text-slate-500">Stay Dates</div>
                  <div className="font-mono text-xs text-slate-900 mt-1">
                    {detailBooking.checkIn} → {detailBooking.checkOut} ({detailBooking.nights} nights)
                  </div>
                </div>
                <div>
                  <div className="text-xs text-slate-500">Payment Receipt</div>
                  <div className="font-mono text-xs font-semibold text-slate-900 mt-1">
                    {detailBooking.paymentReceipt}
                  </div>
                </div>
                <div>
                  <div className="text-xs text-slate-500">Charges (Subtotal + 12% Tax)</div>
                  <div className="font-mono text-xs tabular-nums text-slate-900 mt-1">
                    ${detailBooking.subtotal.toFixed(2)} + ${detailBooking.tax.toFixed(2)} ={' '}
                    <strong>${detailBooking.totalAmount.toFixed(2)}</strong>
                  </div>
                </div>
                <div>
                  <div className="text-xs text-slate-500">Status</div>
                  <div
                    className={`text-xs font-semibold mt-1 ${
                      detailBooking.status === 'CONFIRMED' ? 'text-emerald-700' : 'text-slate-600'
                    }`}
                  >
                    {detailBooking.status}
                    {detailBooking.status === 'CANCELLED' &&
                      ` (Refund $${(detailBooking.totalAmount * 0.9).toFixed(2)})`}
                  </div>
                </div>
              </div>
            </section>
          )}

          {/* Reservations Ledger */}
          <section className="bg-white border border-slate-200 rounded-lg overflow-hidden">
            <div className="px-5 py-3.5 border-b border-slate-200">
              <h2 className="text-sm font-semibold text-slate-900">Reservations Ledger</h2>
            </div>
            {!data || data.bookings.length === 0 ? (
              <div className="p-6 text-center text-sm text-slate-500">No bookings recorded yet.</div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse">
                  <thead>
                    <tr className="border-b border-slate-200 bg-slate-50 text-xs font-semibold text-slate-600">
                      <th className="py-3 px-4">Booking ID</th>
                      <th className="py-3 px-4">Guest</th>
                      <th className="py-3 px-4">Room</th>
                      <th className="py-3 px-4">Dates</th>
                      <th className="py-3 px-4">Receipt</th>
                      <th className="py-3 px-4 text-right">Total</th>
                      <th className="py-3 px-4">Status</th>
                      <th className="py-3 px-4 text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 text-sm">
                    {data.bookings.map((b) => (
                      <tr key={b.bookingId} className="hover:bg-slate-50">
                        <td className="py-3 px-4 font-mono text-xs font-semibold text-slate-900">
                          {b.bookingId}
                        </td>
                        <td className="py-3 px-4">
                          <div className="font-medium text-slate-900">{b.guestName}</div>
                          {b.guestEmail && <div className="text-xs text-slate-500">{b.guestEmail}</div>}
                        </td>
                        <td className="py-3 px-4 text-slate-700">
                          Room {b.roomNumber} · {b.category}
                        </td>
                        <td className="py-3 px-4 font-mono text-xs text-slate-600">
                          {b.checkIn} → {b.checkOut} ({b.nights}n)
                        </td>
                        <td className="py-3 px-4 font-mono text-xs text-slate-600">{b.paymentReceipt}</td>
                        <td className="py-3 px-4 text-right font-mono tabular-nums font-semibold text-slate-900">
                          ${b.totalAmount.toFixed(2)}
                        </td>
                        <td className="py-3 px-4">
                          <span
                            className={`text-xs font-semibold ${
                              b.status === 'CONFIRMED' ? 'text-emerald-700' : 'text-slate-500'
                            }`}
                          >
                            {b.status}
                          </span>
                        </td>
                        <td className="py-3 px-4 text-right whitespace-nowrap">
                          <div className="inline-flex items-center gap-3">
                            <button
                              type="button"
                              onClick={() => setDetailBooking(b)}
                              className="inline-flex items-center gap-1 text-xs font-medium text-slate-700 hover:text-slate-900"
                            >
                              <Eye className="w-3.5 h-3.5" />
                              Details
                            </button>
                            {b.status === 'CONFIRMED' && (
                              <button
                                type="button"
                                disabled={busy}
                                onClick={() => callAction('/api/hotel/cancel', { bookingId: b.bookingId })}
                                className="inline-flex items-center gap-1 text-xs font-medium text-red-700 hover:text-red-800"
                              >
                                <XCircle className="w-3.5 h-3.5" />
                                Cancel
                              </button>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </main>
      )}
    </div>
  );
}
