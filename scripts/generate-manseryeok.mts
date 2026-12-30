import { writeFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';

interface Moment {
  year: number;
  month: number;
  day: number;
  hour: number;
  minute: number;
}

interface Pillar {
  stem: string;
  branch: string;
}

const packagePath = process.argv[2];
if (packagePath === undefined) {
  console.error('사용법: node scripts/generate-manseryeok.mts <saju-kr 패키지 폴더>');
  process.exit(2);
}
const sajuKr = await import(
  pathToFileURL(resolve(packagePath, 'dist/index.js')).href
);
const root = resolve(import.meta.dirname, '..');
const pad = (value: number) => String(value).padStart(2, '0');
const save = (path: string, lines: string[]) =>
  writeFileSync(resolve(root, path), `${lines.join('\n')}\n`);

const MONTH_STARTING_TERMS = new Set(
  sajuKr.SOLAR_TERM_NAMES.filter((_: string, index: number) => index % 2 === 0),
);
const terms: string[] = [];
for (let year = 1900; year <= 2150; year++) {
  const times = sajuKr
    .getSolarTerms(year)
    .filter((term: { name: string }) => MONTH_STARTING_TERMS.has(term.name))
    .map(
      (at: Moment) =>
        `${pad(at.month)}${pad(at.day)}${pad(at.hour)}${pad(at.minute)}`,
    );
  terms.push([year, ...times].join(' '));
}
save('src/main/resources/manseryeok/solar-terms.txt', terms);

function lunarDay(year: number, month: number, day: number, leap: boolean) {
  try {
    return sajuKr.lunarToSolar({ year, month, day, leap }).date;
  } catch (error) {
    if (error instanceof RangeError) return null;
    throw error;
  }
}

const lunarYears: string[] = [];
for (let year = 1912; year <= 2148; year++) {
  const first = lunarDay(year, 1, 1, false);
  let leapMonth = 0;
  const days: number[] = [];
  for (let month = 1; month <= 12; month++) {
    for (const leap of [false, true]) {
      if (lunarDay(year, month, 1, leap) === null) continue;
      if (leap) leapMonth = month;
      days.push(lunarDay(year, month, 30, leap) === null ? 29 : 30);
    }
  }
  lunarYears.push(
    [
      year,
      `${first.year}-${pad(first.month)}-${pad(first.day)}`,
      leapMonth,
      ...days,
    ].join(' '),
  );
}
save('src/main/resources/manseryeok/lunar-years.txt', lunarYears);

let seed = 20270101;
function random(limit: number): number {
  seed = (seed * 48271) % 2147483647;
  return seed % limit;
}

const samples: string[] = [];
function addSample(
  calendar: 'solar' | 'lunar',
  date: { year: number; month: number; day: number },
  leap: boolean,
  time: { hour: number; minute: number } | null,
) {
  let saju;
  try {
    saju = sajuKr.getSaju({ calendar, ...date, leap, ...time });
  } catch (error) {
    if (error instanceof RangeError) return;
    throw error;
  }
  const { year, month, day, hour } = saju.pillars;
  const name = (pillar: Pillar | null) =>
    pillar === null ? '-' : pillar.stem + pillar.branch;
  samples.push(
    [
      calendar,
      date.year,
      date.month,
      date.day,
      leap,
      time === null ? '-' : `${pad(time.hour)}:${pad(time.minute)}`,
      name(year),
      name(month),
      name(day),
      name(hour),
    ].join(' '),
  );
}
const randomTime = () =>
  random(4) === 0 ? null : { hour: random(24), minute: random(60) };

for (let count = 0; count < 1500; count++) {
  const year = 1900 + random(251);
  const date = { year, month: 1 + random(12), day: 1 + random(28) };
  addSample('solar', date, false, randomTime());
}
for (let count = 0; count < 1500; count++) {
  const date = {
    year: 1945 + random(45),
    month: 1 + random(12),
    day: 1 + random(28),
  };
  addSample('solar', date, false, randomTime());
}
for (let year = 1912; year <= 2148; year++) {
  for (let count = 0; count < 4; count++) {
    const date = { year, month: 1 + random(12), day: 1 + random(30) };
    addSample('lunar', date, false, randomTime());
  }
  for (let month = 1; month <= 12; month++) {
    addSample('lunar', { year, month, day: 1 + random(29) }, true, randomTime());
  }
}
for (let year = 1965; year <= 2026; year++) {
  for (const term of sajuKr.getSolarTerms(year)) {
    if (!MONTH_STARTING_TERMS.has(term.name)) continue;
    for (const offset of [-1, 0]) {
      const at = new Date(
        Date.UTC(year, term.month - 1, term.day, term.hour, term.minute) +
          offset * 60_000,
      );
      addSample(
        'solar',
        {
          year: at.getUTCFullYear(),
          month: at.getUTCMonth() + 1,
          day: at.getUTCDate(),
        },
        false,
        { hour: at.getUTCHours(), minute: at.getUTCMinutes() },
      );
    }
  }
}
save('src/test/resources/manseryeok/samples.txt', samples);
console.log(`절기 ${terms.length}년, 음력 ${lunarYears.length}년, 대조 ${samples.length}건`);
