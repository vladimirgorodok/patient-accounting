// Deduction plan is never stored: plan = paymentAmount * method.deductionRate / 100
// only for type == "session". Consultations have no deduction.

export function planForSession(session, methodsById) {
  if (!session || session.type !== 'session') return 0;
  const method = methodsById?.[session.methodId];
  const rate = Number(method?.deductionRate ?? 50) / 100;
  return Math.round((Number(session.paymentAmount) || 0) * rate);
}

/** Whole rubles, no decimals: 1500 → "1 500". */
export function fmtMoney(n) {
  return Math.round(Number(n) || 0).toLocaleString('ru-RU');
}

function inMonth(dateStr, month) {
  return !!dateStr && dateStr.slice(0, 7) === month;
}

// Report for month M ("YYYY-MM"):
// plan: sum plan over type=session, status=done, paymentDate in M.
// fact: sum deductionActual where deductionPaidAt in M.
// debt: type=session, status=done, deductionActual == null (list, all time).
export function monthStats(sessions, methodsById, month) {
  let plan = 0;
  let fact = 0;
  const debt = [];
  for (const s of sessions) {
    if (s.type !== 'session') continue;
    if (s.status === 'done' && inMonth(s.paymentDate, month)) {
      plan += planForSession(s, methodsById);
    }
    if (s.status === 'done' && s.deductionActual == null) {
      debt.push(s);
    }
    if (inMonth(s.deductionPaidAt, month)) {
      fact += Math.round(Number(s.deductionActual) || 0);
    }
  }
  return { plan, fact, debt };
}
