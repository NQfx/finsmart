from datetime import date, datetime, time, timedelta


def _month_anchor(now: date | None = None) -> date:
    return (now or date.today()).replace(day=1)

def _shift_months(d: date, k: int) -> date:
    y, m = d.year, d.month + k
    while m <= 0:
        m += 12; y -= 1
    while m > 12:
        m -= 12; y += 1
    return date(y, m, 1)

def month_window(depth: int, now: date | None = None) -> tuple[datetime, datetime]:
    anchor = _month_anchor(now)
    start = _shift_months(anchor, -(depth - 1))
    end = _shift_months(anchor, 1)
    return datetime.combine(start, time.min), datetime.combine(end, time.min)

def prev_month_window(now: date | None = None) -> tuple[datetime, datetime]:
    anchor = _month_anchor(now)
    start = _shift_months(anchor, -1)
    return datetime.combine(start, time.min), datetime.combine(anchor, time.min)

def day_window(depth: int, now: date | None = None) -> tuple[datetime, datetime]:
    now = now or date.today()
    start = datetime.combine(now - timedelta(days=depth - 1), time.min)
    end = datetime.combine(now + timedelta(days=1), time.min)
    return start, end

def preceding_month_window(depth: int, now: date | None = None) -> tuple[datetime, datetime]:
    month_start, _ = month_window(depth, now=now)
    return month_window(depth, now=month_start.date() - timedelta(days=1))

def preceding_day_window(depth: int, now: date | None = None) -> tuple[datetime, datetime]:
    day_start, _ = day_window(depth, now=now)
    return day_window(depth, now=day_start.date() - timedelta(days=1))