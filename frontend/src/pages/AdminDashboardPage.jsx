import React, { useEffect, useState } from 'react';
import { Users, Landmark, Activity, AlertTriangle, Megaphone, LifeBuoy } from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts';
import AppLayout from '../components/AppLayout';
import apiClient, { extractError } from '../api/client';
import { formatCurrency, formatDateTime, statusBadgeClass } from '../utils/format';

export default function AdminDashboardPage() {
  const [stats, setStats] = useState(null);
  const [tickets, setTickets] = useState([]);
  const [announcement, setAnnouncement] = useState({ title: '', content: '', severity: 'INFO' });
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');

  const load = () => {
    Promise.all([apiClient.get('/admin/dashboard'), apiClient.get('/admin/support-tickets')])
      .then(([sRes, tRes]) => {
        setStats(sRes.data.data);
        setTickets(tRes.data.data || []);
      })
      .catch((err) => setError(extractError(err, 'Failed to load admin dashboard')));
  };

  useEffect(() => { load(); }, []);

  const handlePublishAnnouncement = async (e) => {
    e.preventDefault();
    setMsg('');
    setError('');
    try {
      await apiClient.post('/admin/announcements', announcement);
      setAnnouncement({ title: '', content: '', severity: 'INFO' });
      setMsg('Bank announcement published to all customer dashboards.');
    } catch (err) {
      setError(extractError(err, 'Failed to publish announcement'));
    }
  };

  const handleResolveTicket = async (id) => {
    try {
      await apiClient.patch(`/admin/support-tickets/${id}`, {
        status: 'RESOLVED',
        adminResponse: 'Reviewed and resolved by SmartBank Operations Team.'
      });
      load();
    } catch (err) {
      setError(extractError(err, 'Failed to update ticket'));
    }
  };

  const chartData = stats?.transactionTypeBreakdown
    ? Object.entries(stats.transactionTypeBreakdown).map(([type, count]) => ({ type, count }))
    : [];

  return (
    <AppLayout>
      <div className="space-y-6">
        {msg && <div className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-700">{msg}</div>}
        {error && <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>}

        {stats && (
          <>
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
              <div className="card flex items-center justify-between">
                <div>
                  <p className="text-xs font-semibold text-slate-500">Total Bank Deposits</p>
                  <p className="mt-1 text-2xl font-extrabold text-bank-navy">{formatCurrency(stats.totalBankDeposits)}</p>
                </div>
                <div className="rounded-xl bg-blue-50 p-3 text-bank-blue"><Landmark className="h-5 w-5" /></div>
              </div>
              <div className="card flex items-center justify-between">
                <div>
                  <p className="text-xs font-semibold text-slate-500">Registered Customers</p>
                  <p className="mt-1 text-2xl font-extrabold text-slate-900">{stats.totalCustomers}</p>
                </div>
                <div className="rounded-xl bg-emerald-50 p-3 text-emerald-600"><Users className="h-5 w-5" /></div>
              </div>
              <div className="card flex items-center justify-between">
                <div>
                  <p className="text-xs font-semibold text-slate-500">Total Transactions</p>
                  <p className="mt-1 text-2xl font-extrabold text-slate-900">{stats.totalTransactions}</p>
                </div>
                <div className="rounded-xl bg-indigo-50 p-3 text-indigo-600"><Activity className="h-5 w-5" /></div>
              </div>
              <div className="card flex items-center justify-between">
                <div>
                  <p className="text-xs font-semibold text-slate-500">Suspicious Alerts</p>
                  <p className="mt-1 text-2xl font-extrabold text-rose-600">{stats.suspiciousTransactionsCount}</p>
                </div>
                <div className="rounded-xl bg-rose-50 p-3 text-rose-600"><AlertTriangle className="h-5 w-5" /></div>
              </div>
            </div>

            <div className="grid gap-6 lg:grid-cols-5">
              <div className="card lg:col-span-2">
                <h2 className="text-base font-bold text-slate-900 mb-3">Transaction Volume by Type</h2>
                <div className="h-64">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={chartData}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                      <XAxis dataKey="type" tick={{ fontSize: 11 }} />
                      <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                      <Tooltip />
                      <Bar dataKey="count" fill="#0B3C8A" radius={[6, 6, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </div>

              <div className="card lg:col-span-3">
                <div className="flex items-center gap-2 mb-3">
                  <AlertTriangle className="h-4 w-4 text-rose-600" />
                  <h2 className="text-base font-bold text-slate-900">Flagged Suspicious Patterns</h2>
                </div>
                {stats.recentSuspiciousTransactions.length === 0 ? (
                  <p className="py-10 text-center text-sm text-slate-400">No suspicious transactions flagged.</p>
                ) : (
                  <div className="space-y-2.5">
                    {stats.recentSuspiciousTransactions.map((t) => (
                      <div key={t.id} className="flex items-center justify-between rounded-xl border border-rose-200 bg-rose-50/40 p-3 text-xs">
                        <div>
                          <p className="font-bold text-slate-900">{t.customerName} ({t.accountNumber})</p>
                          <p className="font-mono text-slate-600">{t.transactionRef} • {t.transactionType} • {formatDateTime(t.createdAt)}</p>
                        </div>
                        <span className="font-extrabold text-rose-700">{formatCurrency(t.amount)}</span>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          </>
        )}

        <div className="grid gap-6 lg:grid-cols-2">
          <div className="card">
            <div className="flex items-center gap-2 mb-3">
              <Megaphone className="h-4 w-4 text-bank-blue" />
              <h2 className="text-base font-bold text-slate-900">Publish Service Announcement</h2>
            </div>
            <form onSubmit={handlePublishAnnouncement} className="space-y-3">
              <input required value={announcement.title} onChange={(e) => setAnnouncement({ ...announcement, title: e.target.value })} className="input-field" placeholder="Announcement Title" />
              <select value={announcement.severity} onChange={(e) => setAnnouncement({ ...announcement, severity: e.target.value })} className="input-field">
                <option value="INFO">Info</option>
                <option value="WARNING">Security Warning</option>
              </select>
              <textarea required rows={3} value={announcement.content} onChange={(e) => setAnnouncement({ ...announcement, content: e.target.value })} className="input-field" placeholder="Announcement details..." />
              <button type="submit" className="btn-primary">Publish Announcement</button>
            </form>
          </div>

          <div className="card">
            <div className="flex items-center gap-2 mb-3">
              <LifeBuoy className="h-4 w-4 text-bank-blue" />
              <h2 className="text-base font-bold text-slate-900">Customer Support Queue ({tickets.length})</h2>
            </div>
            {tickets.length === 0 ? (
              <p className="py-8 text-center text-xs text-slate-400">No open support tickets.</p>
            ) : (
              <div className="space-y-2.5 max-h-64 overflow-y-auto">
                {tickets.map((t) => (
                  <div key={t.id} className="rounded-xl border border-slate-200 p-3 text-xs flex items-center justify-between gap-3">
                    <div>
                      <p className="font-bold text-slate-900">{t.ticketRef} — {t.subject}</p>
                      <p className="text-slate-600">{t.customerName} ({t.customerId}) • {t.description}</p>
                    </div>
                    {t.status !== 'RESOLVED' ? (
                      <button onClick={() => handleResolveTicket(t.id)} className="btn-secondary py-1 px-2.5 text-xs whitespace-nowrap">
                        Resolve
                      </button>
                    ) : (
                      <span className={`rounded-full border px-2 py-0.5 text-[10px] font-bold ${statusBadgeClass(t.status)}`}>RESOLVED</span>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </AppLayout>
  );
}
