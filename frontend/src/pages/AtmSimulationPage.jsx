import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { CreditCard, ShieldCheck, ArrowLeft, Printer, CheckCircle2, Delete } from 'lucide-react';
import apiClient, { extractError, generateIdempotencyKey } from '../api/client';
import SmartBankLogo from '../components/SmartBankLogo';
import { formatCurrency, formatDateTime } from '../utils/format';

export default function AtmSimulationPage() {
  // Screens: WELCOME -> PIN -> MENU -> BALANCE | WITHDRAW | STATEMENT | CHANGE_PIN | RECEIPT
  const [screen, setScreen] = useState('WELCOME');
  const [cardInput, setCardInput] = useState('');
  const [pinInput, setPinInput] = useState('');
  const [atmToken, setAtmToken] = useState('');
  const [sessionInfo, setSessionInfo] = useState(null);
  const [balanceData, setBalanceData] = useState(null);
  const [withdrawAmount, setWithdrawAmount] = useState('');
  const [miniTxns, setMiniTxns] = useState([]);
  const [newPin, setNewPin] = useState('');
  const [lastReceipt, setLastReceipt] = useState(null);
  const [statusMessage, setStatusMessage] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const authHeaders = { headers: { Authorization: `Bearer ${atmToken}` } };

  const handleCardInsert = (e) => {
    e.preventDefault();
    if (!cardInput.trim()) return;
    setError('');
    setPinInput('');
    setScreen('PIN');
  };

  const handleKeypadDigit = (digit) => {
    if (screen === 'PIN' && pinInput.length < 4) {
      setPinInput((p) => p + digit);
    } else if (screen === 'WITHDRAW') {
      setWithdrawAmount((a) => (a.length < 6 ? a + digit : a));
    } else if (screen === 'CHANGE_PIN' && newPin.length < 4) {
      setNewPin((p) => p + digit);
    }
  };

  const handleKeypadBackspace = () => {
    if (screen === 'PIN') setPinInput((p) => p.slice(0, -1));
    else if (screen === 'WITHDRAW') setWithdrawAmount((a) => a.slice(0, -1));
    else if (screen === 'CHANGE_PIN') setNewPin((p) => p.slice(0, -1));
  };

  const handlePinSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await apiClient.post('/atm/authenticate', {
        cardOrAccountNumber: cardInput.trim(),
        pin: pinInput
      });
      setAtmToken(res.data.data.atmToken);
      setSessionInfo(res.data.data);
      setScreen('MENU');
    } catch (err) {
      setError(extractError(err, 'PIN verification failed'));
      setPinInput('');
    } finally {
      setLoading(false);
    }
  };

  const openBalance = async () => {
    setError('');
    setLoading(true);
    try {
      const res = await apiClient.get('/atm/balance', authHeaders);
      setBalanceData(res.data.data);
      setScreen('BALANCE');
    } catch (err) {
      setError(extractError(err, 'Unable to read balance'));
    } finally {
      setLoading(false);
    }
  };

  const openMiniStatement = async () => {
    setError('');
    setLoading(true);
    try {
      const res = await apiClient.get('/atm/mini-statement', authHeaders);
      setMiniTxns(res.data.data || []);
      setScreen('STATEMENT');
    } catch (err) {
      setError(extractError(err, 'Unable to print mini statement'));
    } finally {
      setLoading(false);
    }
  };

  const handleWithdraw = async (amountValue) => {
    const amt = Number(amountValue || withdrawAmount);
    if (!amt || amt <= 0) {
      setError('Enter a valid withdrawal amount');
      return;
    }
    setError('');
    setLoading(true);
    try {
      const res = await apiClient.post(
        '/atm/withdraw',
        { amount: amt, pin: pinInput, remarks: 'Virtual ATM Cash Withdrawal', idempotencyKey: generateIdempotencyKey() },
        authHeaders
      );
      setLastReceipt(res.data.data);
      setStatusMessage('Please collect your dispensed cash and receipt.');
      setWithdrawAmount('');
      setScreen('RECEIPT');
    } catch (err) {
      setError(extractError(err, 'Withdrawal declined'));
    } finally {
      setLoading(false);
    }
  };

  const handleChangePin = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await apiClient.put('/atm/change-pin', { currentPin: pinInput, newPin }, authHeaders);
      setPinInput(newPin);
      setNewPin('');
      setLastReceipt(null);
      setStatusMessage('Your 4-digit ATM PIN has been changed successfully.');
      setScreen('RECEIPT');
    } catch (err) {
      setError(extractError(err, 'Failed to change PIN'));
    } finally {
      setLoading(false);
    }
  };

  const ejectCard = () => {
    setScreen('WELCOME');
    setCardInput('');
    setPinInput('');
    setAtmToken('');
    setSessionInfo(null);
    setLastReceipt(null);
    setError('');
    setStatusMessage('');
  };

  return (
    <div className="min-h-screen bg-slate-950 text-white py-6 px-4 flex flex-col items-center">
      {/* Top Bar */}
      <div className="w-full max-w-5xl flex items-center justify-between mb-6">
        <SmartBankLogo light />
        <Link to="/dashboard" className="inline-flex items-center gap-2 rounded-xl bg-white/10 px-4 py-2 text-xs font-semibold text-white hover:bg-white/20">
          <ArrowLeft className="h-4 w-4" /> Exit to Web Banking
        </Link>
      </div>

      {/* Physical ATM Kiosk Chassis */}
      <div className="w-full max-w-5xl rounded-3xl border-4 border-slate-700 bg-gradient-to-b from-slate-800 via-slate-900 to-slate-950 p-5 sm:p-8 shadow-2xl">
        {/* ATM Header Strip */}
        <div className="mb-6 flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-gradient-to-r from-bank-navy to-bank-blue px-5 py-3 border border-blue-400/30">
          <div className="flex items-center gap-2.5">
            <ShieldCheck className="h-5 w-5 text-amber-400" />
            <span className="text-sm font-extrabold tracking-wider uppercase">SmartBank 24x7 Automated Teller Machine</span>
          </div>
          <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-emerald-300">
            <span className="h-2 w-2 rounded-full bg-emerald-400 animate-pulse" /> TERMINAL ONLINE
          </span>
        </div>

        <div className="grid gap-8 lg:grid-cols-12 items-start">
          {/* ATM CRT / LCD Screen */}
          <div className="lg:col-span-8 rounded-2xl border-4 border-slate-700 bg-gradient-to-br from-[#06183A] via-[#0B2D6B] to-[#081F4A] p-6 min-h-[420px] flex flex-col justify-between shadow-inner">
            {error && (
              <div className="mb-4 rounded-xl border border-rose-400/40 bg-rose-500/20 px-4 py-2.5 text-xs font-semibold text-rose-200">
                {error}
              </div>
            )}

            {screen === 'WELCOME' && (
              <div className="my-auto space-y-5 text-center">
                <div className="mx-auto inline-flex rounded-2xl bg-amber-400/15 p-4 text-amber-300 ring-1 ring-amber-400/30">
                  <CreditCard className="h-10 w-10" />
                </div>
                <div>
                  <h1 className="text-2xl font-extrabold text-white">Welcome to SmartBank ATM</h1>
                  <p className="mt-1 text-xs text-blue-200">Insert your 16-digit Debit Card or enter your 12-digit Account Number</p>
                </div>

                <form onSubmit={handleCardInsert} className="mx-auto max-w-sm space-y-3">
                  <input
                    required
                    value={cardInput}
                    onChange={(e) => setCardInput(e.target.value)}
                    className="w-full rounded-xl border border-blue-400/40 bg-slate-950/60 px-4 py-3 text-center font-mono text-sm text-white outline-none focus:border-amber-400"
                    placeholder="Card or Account Number"
                  />
                  <button type="submit" className="btn-gold w-full py-3">Insert Card & Proceed</button>
                </form>

                <div className="flex flex-wrap justify-center gap-2 pt-2 text-[11px]">
                  <button type="button" onClick={() => setCardInput('4532000010001001')} className="rounded-lg bg-white/10 px-3 py-1.5 text-blue-100 hover:bg-white/20">
                    Demo Card 1 (PIN: 1234)
                  </button>
                  <button type="button" onClick={() => setCardInput('4532000010001002')} className="rounded-lg bg-white/10 px-3 py-1.5 text-blue-100 hover:bg-white/20">
                    Demo Card 2 (PIN: 4321)
                  </button>
                </div>
              </div>
            )}

            {screen === 'PIN' && (
              <form onSubmit={handlePinSubmit} className="my-auto mx-auto max-w-xs w-full text-center space-y-5">
                <div>
                  <p className="text-xs font-bold uppercase tracking-widest text-amber-300">PIN Verification</p>
                  <h2 className="mt-1 text-xl font-bold">Enter Your 4-Digit ATM PIN</h2>
                  <p className="mt-1 text-xs text-blue-200 font-mono">{cardInput}</p>
                </div>
                <input
                  type="password"
                  readOnly
                  value={pinInput}
                  className="w-full rounded-xl border border-blue-400/40 bg-slate-950/70 py-3 text-center font-mono text-2xl tracking-[0.75em] text-amber-300"
                  placeholder="••••"
                />
                <div className="flex gap-3">
                  <button type="button" onClick={ejectCard} className="btn-secondary flex-1 bg-white/10 border-white/20 text-white hover:bg-white/20">
                    Cancel
                  </button>
                  <button type="submit" disabled={loading || pinInput.length !== 4} className="btn-gold flex-1">
                    {loading ? 'Verifying...' : 'Enter'}
                  </button>
                </div>
              </form>
            )}

            {screen === 'MENU' && sessionInfo && (
              <div className="space-y-6">
                <div className="flex flex-wrap items-center justify-between border-b border-white/15 pb-3">
                  <div>
                    <p className="text-xs text-blue-200">Card Holder</p>
                    <p className="text-base font-bold text-white">{sessionInfo.cardHolderName}</p>
                  </div>
                  <div className="text-right text-xs">
                    <p className="font-mono text-amber-300">{sessionInfo.maskedCardNumber}</p>
                    <p className="text-blue-200">{sessionInfo.accountType}</p>
                  </div>
                </div>

                <p className="text-center text-sm font-semibold text-blue-100">Please Select a Transaction</p>

                <div className="grid gap-3 sm:grid-cols-2">
                  <button onClick={openBalance} className="rounded-xl bg-white/10 p-4 text-left font-bold hover:bg-amber-400 hover:text-slate-950 transition border border-white/15">
                    1. Balance Enquiry
                  </button>
                  <button onClick={() => { setError(''); setWithdrawAmount(''); setScreen('WITHDRAW'); }} className="rounded-xl bg-white/10 p-4 text-left font-bold hover:bg-amber-400 hover:text-slate-950 transition border border-white/15">
                    2. Cash Withdrawal
                  </button>
                  <button onClick={openMiniStatement} className="rounded-xl bg-white/10 p-4 text-left font-bold hover:bg-amber-400 hover:text-slate-950 transition border border-white/15">
                    3. Mini Statement
                  </button>
                  <button onClick={() => { setError(''); setNewPin(''); setScreen('CHANGE_PIN'); }} className="rounded-xl bg-white/10 p-4 text-left font-bold hover:bg-amber-400 hover:text-slate-950 transition border border-white/15">
                    4. PIN Change
                  </button>
                </div>

                <div className="pt-2 text-right">
                  <button onClick={ejectCard} className="rounded-xl bg-rose-500/80 px-4 py-2 text-xs font-bold text-white hover:bg-rose-500">
                    Eject Card
                  </button>
                </div>
              </div>
            )}

            {screen === 'BALANCE' && balanceData && (
              <div className="my-auto space-y-5 text-center">
                <p className="text-xs font-bold uppercase tracking-widest text-amber-300">Available Account Balance</p>
                <p className="text-4xl font-extrabold text-white">{formatCurrency(balanceData.balance)}</p>
                <p className="text-xs text-blue-200">
                  Account: {balanceData.maskedAccountNumber} • Today Withdrawn: {formatCurrency(balanceData.todayWithdrawn)} / {formatCurrency(balanceData.dailyWithdrawalLimit)}
                </p>
                <div className="flex justify-center gap-3 pt-3">
                  <button onClick={() => setScreen('MENU')} className="btn-gold">Return to Main Menu</button>
                  <button onClick={ejectCard} className="rounded-xl bg-white/10 px-4 py-2 text-xs font-bold">Eject Card</button>
                </div>
              </div>
            )}

            {screen === 'WITHDRAW' && (
              <div className="space-y-5">
                <h2 className="text-lg font-bold text-center">Select Fast Cash or Enter Amount</h2>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
                  {[500, 1000, 2000, 5000].map((amt) => (
                    <button key={amt} disabled={loading} onClick={() => handleWithdraw(amt)} className="rounded-xl bg-white/10 py-3 font-bold hover:bg-amber-400 hover:text-slate-950 transition border border-white/15">
                      ₹{amt}
                    </button>
                  ))}
                </div>
                <div className="mx-auto max-w-xs space-y-3 pt-2">
                  <input
                    readOnly
                    value={withdrawAmount}
                    className="w-full rounded-xl border border-blue-400/40 bg-slate-950/70 py-3 text-center font-mono text-xl text-amber-300"
                    placeholder="Use keypad for custom amount"
                  />
                  <div className="flex gap-3">
                    <button onClick={() => setScreen('MENU')} className="rounded-xl bg-white/10 flex-1 py-2.5 text-xs font-bold">Back</button>
                    <button disabled={loading} onClick={() => handleWithdraw(withdrawAmount)} className="btn-gold flex-1">
                      {loading ? 'Dispensing...' : 'Withdraw'}
                    </button>
                  </div>
                </div>
              </div>
            )}

            {screen === 'STATEMENT' && (
              <div className="space-y-4">
                <div className="flex items-center justify-between">
                  <h2 className="text-base font-bold text-amber-300">ATM Mini Statement (Latest Transactions)</h2>
                  <button onClick={() => setScreen('MENU')} className="text-xs font-bold underline">Main Menu</button>
                </div>
                <div className="rounded-xl bg-white text-slate-900 p-4 font-mono text-xs space-y-2 max-h-64 overflow-y-auto">
                  {miniTxns.length === 0 ? <p>No transactions found.</p> : miniTxns.map((t) => (
                    <div key={t.id} className="flex justify-between border-b border-dashed border-slate-300 pb-1.5">
                      <div>
                        <p className="font-bold">{t.transactionType} ({t.direction})</p>
                        <p className="text-[10px] text-slate-500">{formatDateTime(t.createdAt)} • {t.transactionRef}</p>
                      </div>
                      <div className="text-right">
                        <p className="font-bold">{t.direction === 'CREDIT' ? '+' : '-'}{formatCurrency(t.amount)}</p>
                        <p className="text-[10px] text-slate-500">Bal: {formatCurrency(t.balanceAfter)}</p>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {screen === 'CHANGE_PIN' && (
              <form onSubmit={handleChangePin} className="my-auto mx-auto max-w-xs w-full text-center space-y-4">
                <h2 className="text-lg font-bold">Enter New 4-Digit PIN</h2>
                <input
                  type="password"
                  readOnly
                  value={newPin}
                  className="w-full rounded-xl border border-blue-400/40 bg-slate-950/70 py-3 text-center font-mono text-2xl tracking-[0.75em] text-amber-300"
                  placeholder="••••"
                />
                <div className="flex gap-3">
                  <button type="button" onClick={() => setScreen('MENU')} className="rounded-xl bg-white/10 flex-1 py-2.5 text-xs font-bold">Back</button>
                  <button type="submit" disabled={loading || newPin.length !== 4} className="btn-gold flex-1">Update PIN</button>
                </div>
              </form>
            )}

            {screen === 'RECEIPT' && (
              <div className="my-auto text-center space-y-4">
                <div className="mx-auto inline-flex rounded-full bg-emerald-500/20 p-3 text-emerald-300">
                  <CheckCircle2 className="h-8 w-8" />
                </div>
                <h2 className="text-xl font-extrabold text-white">Transaction Complete</h2>
                <p className="text-xs text-blue-100">{statusMessage}</p>
                {lastReceipt && (
                  <div className="mx-auto max-w-xs rounded-xl bg-white p-4 text-left font-mono text-xs text-slate-900 shadow-lg">
                    <p className="text-center font-bold border-b border-dashed border-slate-400 pb-2 mb-2">SMARTBANK ATM RECEIPT</p>
                    <p>REF: {lastReceipt.transactionRef}</p>
                    <p>AMT: {formatCurrency(lastReceipt.amount)}</p>
                    <p>BAL: {formatCurrency(lastReceipt.balanceAfter)}</p>
                    <p>TIME: {formatDateTime(lastReceipt.createdAt)}</p>
                  </div>
                )}
                <div className="flex justify-center gap-3 pt-2">
                  <button onClick={() => window.print()} className="rounded-xl bg-white/10 px-4 py-2 text-xs font-bold inline-flex items-center gap-1.5">
                    <Printer className="h-3.5 w-3.5" /> Print
                  </button>
                  <button onClick={() => setScreen('MENU')} className="btn-gold">Main Menu</button>
                  <button onClick={ejectCard} className="rounded-xl bg-rose-500/80 px-4 py-2 text-xs font-bold">Eject Card</button>
                </div>
              </div>
            )}
          </div>

          {/* Physical Numeric Keypad + Card / Cash Slots */}
          <div className="lg:col-span-4 space-y-5">
            <div className="rounded-2xl border border-slate-700 bg-slate-900/90 p-5">
              <p className="mb-3 text-center text-[11px] font-bold uppercase tracking-widest text-slate-400">Encrypted PIN Pad</p>
              <div className="grid grid-cols-3 gap-2.5">
                {['1', '2', '3', '4', '5', '6', '7', '8', '9'].map((d) => (
                  <button
                    key={d}
                    type="button"
                    onClick={() => handleKeypadDigit(d)}
                    className="rounded-xl border border-slate-600 bg-slate-800 py-3 font-mono text-lg font-bold text-white shadow hover:bg-slate-700 active:scale-95 transition"
                  >
                    {d}
                  </button>
                ))}
                <button
                  type="button"
                  onClick={ejectCard}
                  className="rounded-xl bg-rose-700/80 py-3 text-xs font-bold text-white hover:bg-rose-600"
                >
                  CANCEL
                </button>
                <button
                  type="button"
                  onClick={() => handleKeypadDigit('0')}
                  className="rounded-xl border border-slate-600 bg-slate-800 py-3 font-mono text-lg font-bold text-white shadow hover:bg-slate-700 active:scale-95 transition"
                >
                  0
                </button>
                <button
                  type="button"
                  onClick={handleKeypadBackspace}
                  className="rounded-xl bg-amber-500/90 py-3 text-xs font-bold text-slate-950 hover:bg-amber-400 flex items-center justify-center"
                >
                  <Delete className="h-4 w-4" />
                </button>
              </div>
            </div>

            <div className="rounded-2xl border border-slate-700 bg-slate-950 p-4 space-y-3 text-xs">
              <div>
                <p className="text-[10px] font-bold uppercase text-slate-400 mb-1">Card Reader Slot</p>
                <div className="h-3 rounded-full bg-slate-800 border border-emerald-500/40 flex items-center px-2">
                  <span className={`h-1.5 w-full rounded-full ${sessionInfo ? 'bg-emerald-400' : 'bg-slate-600'}`} />
                </div>
              </div>
              <div>
                <p className="text-[10px] font-bold uppercase text-slate-400 mb-1">Cash Dispenser Shutter</p>
                <div className="h-5 rounded-lg bg-slate-800 border border-slate-700 flex items-center justify-center text-[10px] text-slate-400 font-mono">
                  {screen === 'RECEIPT' && lastReceipt ? '💵 CASH DISPENSED' : 'SHUTTER CLOSED'}
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
