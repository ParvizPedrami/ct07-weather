# Пример ответа Open-Meteo (Москва, конец ноября) с временем «сейчас»: python3 fixture.py > fixture.json
import json, datetime as dt, math
off = 3 * 3600
now = dt.datetime.now(dt.timezone.utc).replace(tzinfo=None) + dt.timedelta(seconds=off)
h0 = now.replace(minute=0, second=0, microsecond=0)
fmt = lambda t: t.strftime('%Y-%m-%dT%H:%M')
hours = [h0 + dt.timedelta(hours=i) for i in range(24)]
temps, codes, pops, isday = [], [], [], []
for t in hours:
    x = t.hour + t.minute / 60
    temps.append(round(-2.0 + 2.2 * math.sin((x - 9) / 24 * 2 * math.pi) - (0.04 * (t - h0).total_seconds() / 3600), 1))
    d = 1 if 9 <= t.hour < 16 else 0
    isday.append(d)
    codes.append(71 if (t - h0).total_seconds() < 4 * 3600 else (3 if t.hour < 10 else 2))
    pops.append(60 if codes[-1] == 71 else 15)
days = [h0.date() + dt.timedelta(days=i) for i in range(7)]
dc = [71, 3, 2, 73, 61, 0, 1]
mx = [-0.6, -1.2, -3.4, -0.2, 1.8, -4.1, -6.3]
mn = [-4.3, -5.0, -8.7, -3.9, -0.4, -10.2, -12.6]
pp = [70, 25, 10, 85, 90, 0, 5]
rs = [1.4, 0.1, 0.0, 4.6, 6.2, 0.0, 0.0]
ws = [5.1, 4.2, 3.0, 7.4, 8.8, 2.6, 2.1]
o = {"latitude": 55.75, "longitude": 37.625, "utc_offset_seconds": off, "timezone": "Europe/Moscow",
     "current": {"time": fmt(now.replace(minute=(now.minute // 15) * 15)), "temperature_2m": temps[0], "apparent_temperature": -7.6,
                 "relative_humidity_2m": 88, "weather_code": 71, "is_day": isday[0], "wind_speed_10m": 4.3,
                 "wind_direction_10m": 225, "wind_gusts_10m": 9.1, "surface_pressure": 993.4, "precipitation": 0.3},
     "hourly": {"time": [fmt(t) for t in hours], "temperature_2m": temps, "weather_code": codes,
                "precipitation_probability": pops, "is_day": isday},
     "daily": {"time": [d.isoformat() for d in days], "weather_code": dc, "temperature_2m_max": mx, "temperature_2m_min": mn,
               "precipitation_probability_max": pp, "precipitation_sum": rs, "wind_speed_10m_max": ws,
               "sunrise": [d.isoformat() + "T08:39" for d in days], "sunset": [d.isoformat() + "T16:02" for d in days]}}
print(json.dumps(o, ensure_ascii=False))
