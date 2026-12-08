"use strict";

const { STORY, TRACKS, LISTENERS, DECOR } = require("./story-content");

const INCOME_INTERVAL = 5_000;
const MAX_IDLE_INTERVALS = 36;
const WARM_UP_DURATION = 12_000;
const WARM_UP_COOLDOWN = 90_000;
const LARGE_NOTE_COOLDOWN = 24_000;
const COMPLETION_REWARD = 6;
const ENCORE_REWARD = 12;
const TRACK_BY_ID = new Map(TRACKS.map(track => [track.id, track]));
const LISTENER_BY_ID = new Map(LISTENERS.map(listener => [listener.id, listener]));
const DECOR_BY_ID = new Map(DECOR.map(item => [item.id, item]));
const CUE_IDS = new Set(STORY.flatMap(page => page.cues.map(cue => cue.id)));
const BASE_ITEMS = DECOR.filter(item => item.cost === 0 && item.storyRequired === 0);
const BASE_APPEARANCE = Object.fromEntries(BASE_ITEMS.map(item => [item.slot, item.id]));

function count(value, fallback = 0) {
  return Number.isSafeInteger(value) && value >= 0 ? value : fallback;
}

function validIds(values, lookup) {
  return Array.isArray(values) ? [...new Set(values.filter(id => lookup.has(id)))] : [];
}

function readCounts(lookup, saved) {
  return Object.fromEntries(Array.from(lookup.keys(), id => [id, count(saved?.[id])]));
}

function createProgress(saved, now = Date.now()) {
  const storyStep = Math.min(count(saved?.storyStep), STORY.length);
  const appearance = { ...BASE_APPEARANCE };
  const owned = validIds(saved?.owned, DECOR_BY_ID);
  const progress = {
    notes: count(saved?.notes),
    tapLevel: Math.max(1, count(saved?.tapLevel)),
    gearLevel: count(saved?.gearLevel),
    totalTaps: count(saved?.totalTaps),
    debutFans: Math.min(5, count(saved?.debutFans)),
    completions: readCounts(TRACK_BY_ID, saved?.completions),
    listenerLevels: readCounts(LISTENER_BY_ID, saved?.listenerLevels),
    unlocked: [...new Set([TRACKS[0].id, ...validIds(saved?.unlocked, TRACK_BY_ID)])],
    encoreCount: count(saved?.encoreCount),
    storyStep,
    heard: [...new Set([
      ...STORY.slice(0, storyStep).flatMap(page => page.cues.map(cue => cue.id)),
      ...validIds(saved?.heard, CUE_IDS),
    ])],
    rooftopVisited: Boolean(saved?.rooftopVisited),
    appearance,
    owned,
    idleThrough: Math.min(now, count(saved?.idleThrough, now)),
    warmUpThrough: count(saved?.warmUpThrough),
    warmUpUntil: count(saved?.warmUpUntil),
    warmUpReadyAt: count(saved?.warmUpReadyAt),
    warmUpUses: count(saved?.warmUpUses),
    largeNoteReadyAt: count(saved?.largeNoteReadyAt),
  };
  for (const slot of Object.keys(appearance)) {
    const savedItem = DECOR_BY_ID.get(saved?.appearance?.[slot]);
    if (savedItem?.slot === slot && owns(progress, savedItem)) appearance[slot] = savedItem.id;
  }
  progress.rooftopVisited ||= appearance.venue === "rooftop_venue";
  return progress;
}

function notesPerInterval(progress) {
  return progress.gearLevel * 2 + LISTENERS.reduce(
    (notes, listener) => notes + progress.listenerLevels[listener.id] * listener.notesPerLevel,
    0,
  );
}

function counts(progress) {
  let total = 0;
  let distinct = 0;
  for (const completed of Object.values(progress.completions)) {
    total += completed;
    if (completed > 0) distinct += 1;
  }
  return { total, fans: total === 0 ? progress.debutFans : distinct * 6 + total - distinct };
}

function collectIncome(progress, now) {
  const idleRate = notesPerInterval(progress);
  const intervals = Math.floor((now - progress.idleThrough) / INCOME_INTERVAL);
  let notes = 0;
  if (idleRate > 0 && intervals > 0) {
    // Keep the incomplete interval and consume the rest, including time past the offline cap.
    progress.idleThrough += intervals * INCOME_INTERVAL;
    notes += Math.min(intervals, MAX_IDLE_INTERVALS) * idleRate;
  }
  const warmUpSeconds = Math.floor((Math.min(now, progress.warmUpUntil) - progress.warmUpThrough) / 1_000);
  if (warmUpSeconds > 0) {
    progress.warmUpThrough += warmUpSeconds * 1_000;
    notes += warmUpSeconds * progress.tapLevel;
  }
  progress.notes += notes;
  return notes;
}

function growth(progress) {
  const guitarUpgrades = progress.tapLevel - 1;
  const gearUpgrades = progress.gearLevel;
  return [
    {
      id: "guitar",
      title: "기타 연습",
      level: progress.tapLevel,
      cost: 8 + 6 * guitarUpgrades + 4 * guitarUpgrades * (guitarUpgrades - 1),
      nextYield: progress.tapLevel + 1,
    },
    {
      id: "gear",
      title: "녹음 장비",
      level: progress.gearLevel,
      cost: 16 + 12 * gearUpgrades + 8 * gearUpgrades * (gearUpgrades - 1),
      nextYield: (progress.gearLevel + 1) * 2,
    },
  ];
}

function fanUpgradeCost(listener, level) {
  const upgrades = level - 1;
  return listener.notesPerLevel * (14 + 14 * upgrades + 4 * upgrades * (upgrades - 1));
}

function owns(progress, item) {
  return item.cost === 0 ? progress.storyStep >= item.storyRequired : progress.owned.includes(item.id);
}

function canEquip(progress, item, fans) {
  return owns(progress, item) ||
    fans >= item.fansRequired && progress.storyStep >= item.storyRequired && progress.notes >= item.cost;
}

function isUnlocked(progress, id) {
  return progress.unlocked.includes(id);
}

function requirementStatus(progress, requirement, upgrades) {
  const { type, id, level } = requirement;
  switch (type) {
    case "tap":
      return [progress.totalTaps > 0, "해원의 방에서 기타를 한 번 탭하면 첫 녹음이 열려요."];
    case "upgrade": {
      const upgrade = upgrades.find(item => item.id === id);
      return [
        upgrade.level >= level,
        `${upgrade.title} Lv.${level}에서 열려요. 지금은 Lv.${upgrade.level}예요. 다음 강화에 음표 ${upgrade.cost}개가 필요해요.`,
      ];
    }
    case "performance":
      return [progress.completions[id] > 0, `〈${TRACK_BY_ID.get(id).title}〉를 처음부터 끝까지 재생해 주세요.`];
    case "warmUp":
      return [progress.warmUpUses > 0, "성장에서 ‘손 풀기’를 한 번 사용하면 다음 합주 녹음이 열려요."];
    case "visitRooftop":
      return [progress.rooftopVisited, "옥상 온실에 한 번 들르면 태경의 가이드를 들을 수 있어요."];
    case "unlock":
      return [isUnlocked(progress, id), `〈${TRACK_BY_ID.get(id).title}〉를 해금하면 다음 날 아침 이야기를 볼 수 있어요.`];
  }
}

function storyStatus(progress, index, upgrades) {
  const page = STORY[index];
  const [met, message] = requirementStatus(progress, page.requirement, upgrades);
  const available = index <= progress.storyStep;
  const complete = index < progress.storyStep;
  return {
    ...page,
    index,
    available,
    complete,
    requirementMet: complete || met,
    requirementLabel: complete || met ? "" : message,
    canAdvance: index === progress.storyStep && met && page.cues.every(cue => progress.heard.includes(cue.id)),
    cues: page.cues.map(cue => ({ ...cue, heard: complete || progress.heard.includes(cue.id) })),
  };
}

function view(progress) {
  const { total, fans } = counts(progress);
  const upgrades = growth(progress);
  const fanCards = LISTENERS.map(listener => {
    const level = progress.listenerLevels[listener.id];
    const cost = level > 0 ? fanUpgradeCost(listener, level) : 0;
    return {
      ...listener,
      level,
      cost,
      income: level * listener.notesPerLevel,
      nextYield: (level + 1) * listener.notesPerLevel,
      canRecruit: level === 0 && fans >= listener.required,
      canUpgrade: level > 0 && progress.notes >= cost,
    };
  });
  return {
    notes: progress.notes,
    fanCount: fans,
    notesPerTap: progress.tapLevel,
    notesPerInterval: notesPerInterval(progress),
    totalTaps: progress.totalTaps,
    totalCompletions: total,
    encoreCount: progress.encoreCount,
    largeNoteReadyAt: progress.largeNoteReadyAt,
    warmUp: {
      unlocked: progress.tapLevel >= 2,
      activeUntil: progress.warmUpUntil,
      readyAt: progress.warmUpReadyAt,
      uses: progress.warmUpUses,
    },
    growth: upgrades.map(upgrade => ({ ...upgrade, canUpgrade: progress.notes >= upgrade.cost })),
    fans: fanCards,
    appearance: { ...progress.appearance },
    decor: DECOR.map(item => ({
      ...item,
      owned: owns(progress, item),
      equipped: progress.appearance[item.slot] === item.id,
      canEquip: canEquip(progress, item, fans),
    })),
    tracks: TRACKS.map(track => {
      const unlocked = isUnlocked(progress, track.id);
      return {
        ...track,
        unlocked,
        canUnlock: !unlocked && progress.storyStep > track.unlockAfter,
        unlockLabel: STORY[track.unlockAfter]?.title ?? "",
        completions: progress.completions[track.id],
      };
    }),
    story: {
      step: progress.storyStep,
      pages: STORY.map((_, index) => storyStatus(progress, index, upgrades)),
      endingReplies: fanCards.filter(fan => fan.level > 0).map(({ id, title, ending }) => ({ id, title, ending })),
    },
  };
}

function apply(progress, action, now = Date.now()) {
  const earned = collectIncome(progress, now);
  const ok = (extra) => ({ ok: true, changed: true, ...extra });
  const idle = { ok: true, changed: earned > 0, earned };
  const fail = message => ({ ok: false, changed: earned > 0, message });
  const { id, type } = action ?? {};
  switch (type) {
    case "tick":
      return idle;
    case "tap":
      progress.totalTaps += 1;
      progress.notes += progress.tapLevel;
      return ok({ earned: progress.tapLevel });
    case "upgrade": {
      const upgrade = growth(progress).find(item => item.id === id);
      if (!upgrade || progress.notes < upgrade.cost) return fail("강화에 필요한 음표가 부족해요.");
      progress.notes -= upgrade.cost;
      if (id === "guitar") progress.tapLevel += 1;
      else {
        progress.gearLevel += 1;
        progress.idleThrough = now;
      }
      return ok();
    }
    case "warmUp":
      if (progress.tapLevel < 2 || now < progress.warmUpReadyAt) return fail("아직 손 풀기를 시작할 수 없어요.");
      progress.warmUpUses += 1;
      progress.warmUpThrough = now;
      progress.warmUpUntil = now + WARM_UP_DURATION;
      progress.warmUpReadyAt = now + WARM_UP_COOLDOWN;
      return ok();
    case "recruit":
    case "upgradeFan": {
      const listener = LISTENER_BY_ID.get(id);
      if (!listener) return fail("팬을 찾을 수 없어요.");
      const level = progress.listenerLevels[id];
      const recruiting = type === "recruit";
      if (recruiting && (level !== 0 || counts(progress).fans < listener.required)) {
        return fail("팬 영입 조건을 아직 충족하지 못했어요.");
      }
      if (!recruiting && level === 0) return fail("팬을 먼저 영입해 주세요.");
      const cost = recruiting ? 0 : fanUpgradeCost(listener, level);
      if (progress.notes < cost) return fail("강화에 필요한 음표가 부족해요.");
      progress.notes -= cost;
      progress.listenerLevels[id] = level + 1;
      progress.idleThrough = now;
      return ok();
    }
    case "unlock": {
      const track = TRACK_BY_ID.get(id);
      if (!track || progress.storyStep <= track.unlockAfter) return fail("연습장을 더 진행해 주세요.");
      if (isUnlocked(progress, id)) return idle;
      progress.unlocked.push(id);
      return ok({ message: `〈${track.title}〉를 열었어요.` });
    }
    case "equip": {
      const item = DECOR_BY_ID.get(id);
      if (!item || !canEquip(progress, item, counts(progress).fans)) {
        return fail("꾸미기 항목의 구매 조건을 확인해 주세요.");
      }
      if (!owns(progress, item)) {
        progress.notes -= item.cost;
        progress.owned.push(id);
      }
      if (id === "rooftop_venue") progress.rooftopVisited = true;
      progress.appearance[item.slot] = id;
      return ok({ message: `${item.title}을(를) 적용했어요.` });
    }
    case "cueCompleted": {
      const index = action.index ?? progress.storyStep;
      if (!Number.isInteger(index) || index < 0 || index >= STORY.length || index > progress.storyStep) {
        return fail("지금은 이 녹음을 열 수 없어요.");
      }
      const page = storyStatus(progress, index, growth(progress));
      if (!page.requirementMet || !page.cues.some(cue => cue.id === id)) return fail("지금은 이 녹음을 열 수 없어요.");
      if (progress.heard.includes(id)) return idle;
      progress.heard.push(id);
      return ok();
    }
    case "advanceStory": {
      const index = action.index;
      if (index !== progress.storyStep || !STORY[index]) return fail("현재 장면을 확인해 주세요.");
      const page = storyStatus(progress, index, growth(progress));
      if (!page.canAdvance) return fail(page.requirementLabel || "이 장면의 녹음을 끝까지 들어 주세요.");
      progress.storyStep += 1;
      return ok();
    }
    case "completeTrack": {
      if (!TRACK_BY_ID.has(id) || !isUnlocked(progress, id)) return fail("해금된 곡을 연주해 주세요.");
      const { total } = counts(progress);
      progress.completions[id] += 1;
      progress.notes += COMPLETION_REWARD;
      if (total === 0 || (total + 1) % 3 === 0) progress.encoreCount += 1;
      return ok({ earned: COMPLETION_REWARD, message: `완주 보상으로 음표 ${COMPLETION_REWARD}개를 받았어요.` });
    }
    case "trackPosition": {
      if (id !== TRACKS[0].id || counts(progress).total > 0) return idle;
      const { position } = action;
      const fans = position >= 30 ? 5 : position >= 15 ? 2 : 0;
      if (fans <= progress.debutFans) return idle;
      progress.debutFans = fans;
      return ok();
    }
    case "claimEncore":
      if (progress.encoreCount === 0) return fail("받을 앵콜이 없어요.");
      progress.encoreCount -= 1;
      progress.notes += ENCORE_REWARD;
      return ok({ earned: ENCORE_REWARD });
    case "claimLargeNote": {
      if (now < progress.largeNoteReadyAt) return fail("큰 음표가 나타날 때까지 기다려 주세요.");
      const reward = progress.tapLevel * 3;
      progress.notes += reward;
      progress.largeNoteReadyAt = now + LARGE_NOTE_COOLDOWN;
      return ok({ earned: reward });
    }
    default:
      return fail("알 수 없는 행동이에요.");
  }
}

module.exports = { TRACKS, STORY, LISTENERS, DECOR, createProgress, view, apply };
