export const formatCurrency = (amount) => {
  const num = Number(amount ?? 0);
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2
  }).format(num);
};

export const formatDateTime = (isoString) => {
  if (!isoString) return '-';
  return new Date(isoString).toLocaleString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  });
};

export const statusBadgeClass = (status) => {
  switch (status) {
    case 'ACTIVE':
    case 'SUCCESS':
    case 'VERIFIED':
    case 'RESOLVED':
      return 'bg-emerald-50 text-emerald-700 border-emerald-200';
    case 'FROZEN':
    case 'WARNING':
    case 'IN_PROGRESS':
    case 'PENDING':
      return 'bg-amber-50 text-amber-700 border-amber-200';
    case 'INACTIVE':
    case 'BLOCKED':
    case 'FAILED':
      return 'bg-rose-50 text-rose-700 border-rose-200';
    default:
      return 'bg-slate-100 text-slate-700 border-slate-200';
  }
};
