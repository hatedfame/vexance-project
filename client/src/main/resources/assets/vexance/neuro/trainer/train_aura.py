"""Обучение нейро-ауры: одна GRU, NLL по смеси гауссиан.

Протокол для клиента (NeuroTrainer):

    @@model <json>                                  готовая модель, одна строка
    прогресс <N>% эпоха <N> val <x> лучший <y>      строка прогресса
    !! <текст>                                      ошибка, код выхода 2
"""

import argparse
import csv
import glob
import json
import math
import os
import sys
import time

import numpy as np

from common import (
    FEATURE_NAMES,
    FEATURE_COUNT,
    FORMAT,
    AimGRU,
    dump_payload,
    export_payload,
    mixture_nll,
    normalize,
    state_from_payload,
)

SEQ = 48
STRIDE = 16
BATCH = 32
LR = 3.0e-3
DEFAULT_HIDDEN = 64
DEFAULT_MIX = 4
MIN_SAMPLES = 600
MIN_VAL_RUNS = 8
ROWS_PER_MINUTE = 1200.0


def fail(message):
    print("!! " + str(message), flush=True)
    sys.exit(2)


def read_dataset(path):
    with open(path, "r", encoding="utf-8", newline="") as handle:
        reader = csv.reader(handle)
        try:
            header = next(reader)
        except StopIteration:
            return []
        index = {name: position for position, name in enumerate(header)}
        needed = ("t", "dyaw", "dpitch", "target", "session") + FEATURE_NAMES
        for name in needed:
            if name not in index:
                return None

        rows = []
        for line in reader:
            if not line:
                continue
            try:
                tick = int(line[index["t"]])
                dyaw = float(line[index["dyaw"]])
                dpitch = float(line[index["dpitch"]])
                target = line[index["target"]]
                session = line[index["session"]]
                features = [float(line[index[name]]) for name in FEATURE_NAMES]
            except (ValueError, IndexError):
                continue

            if not all(math.isfinite(value) for value in features):
                continue
            if not (math.isfinite(dyaw) and math.isfinite(dpitch)):
                continue
            rows.append((session, target, tick, dyaw, dpitch, features))
        return rows


def load_rows(data_dir, datasets):
    if datasets:
        names = [name.strip() for name in datasets.split(",") if name.strip()]
        paths = [os.path.join(data_dir, name + ".csv") for name in names]
    else:
        paths = sorted(glob.glob(os.path.join(data_dir, "*.csv")))

    paths = [path for path in paths if os.path.isfile(path)]
    if not paths:
        fail("нет CSV в {}".format(data_dir))

    rows = []
    for path in paths:
        loaded = read_dataset(path)
        if loaded is None:
            print("пропущен {}: старый формат".format(os.path.basename(path)), flush=True)
            continue
        rows.extend(loaded)
    if len(rows) < MIN_SAMPLES:
        fail("мало данных: {} строк, нужно {}".format(len(rows), MIN_SAMPLES))
    return rows


def build_runs(rows):
    runs = []
    current = None
    last_key = None
    last_tick = None

    for session, target, tick, dyaw, dpitch, features in rows:
        key = (session, target)
        contiguous = current is not None and key == last_key and tick == last_tick + 1
        if not contiguous:
            if current is not None and len(current[0]) > 1:
                runs.append(current)
            current = ([], [])
        current[0].append(features)
        current[1].append((dyaw, dpitch))
        last_key = key
        last_tick = tick

    if current is not None and len(current[0]) > 1:
        runs.append(current)
    return runs


def group_sessions(rows):
    sessions = {}
    for session, target, tick, dyaw, dpitch, features in rows:
        sessions.setdefault(session, []).append((session, target, tick, dyaw, dpitch, features))
    return sessions


def make_windows(runs):
    windows = []
    for features, targets in runs:
        length = len(features)
        if length <= SEQ:
            windows.append((np.asarray(features, dtype=np.float32),
                            np.asarray(targets, dtype=np.float32)))
            continue

        start = 0
        while start < length - 1:
            end = min(start + SEQ, length)
            windows.append((np.asarray(features[start:end], dtype=np.float32),
                            np.asarray(targets[start:end], dtype=np.float32)))
            if end >= length:
                break
            start += STRIDE
    return windows


def make_batches(windows, batch_size, generator=None):
    order = np.arange(len(windows))
    if generator is not None:
        generator.shuffle(order)

    for offset in range(0, len(order), batch_size):
        chunk = order[offset:offset + batch_size]
        yield [windows[index] for index in chunk]


def normalize_windows(windows, mean, std):
    return [(normalize(features, mean, std), targets) for features, targets in windows]


def pack_batch(batch):
    import torch

    lengths = [len(features) for features, _ in batch]
    max_length = max(lengths)
    width = len(batch)
    features = np.zeros((width, max_length, FEATURE_COUNT), dtype=np.float32)
    targets = np.zeros((width, max_length, 2), dtype=np.float32)
    mask = np.zeros((width, max_length), dtype=np.float32)

    for row, (feature_rows, target_rows) in enumerate(batch):
        length = len(feature_rows)
        features[row, :length] = feature_rows
        targets[row, :length] = target_rows
        mask[row, :length] = 1.0

    return (
        torch.from_numpy(features),
        torch.from_numpy(targets),
        torch.from_numpy(mask),
        torch.tensor(lengths, dtype=torch.int64),
    )


def evaluate(model, windows, batch_size):
    import torch

    if not windows:
        return float("nan")

    model.eval()
    total = 0.0
    weighted = 0
    with torch.no_grad():
        for batch in make_batches(windows, batch_size):
            features, targets, mask, lengths = pack_batch(batch)
            moving, logits, means, logsig, _ = model(features)
            loss = mixture_nll(moving, logits, means, logsig, targets, mask)
            count = int(mask.sum().item())
            total += float(loss.item()) * count
            weighted += count
    return total / max(1, weighted)


def train_seed(seed, train_windows, val_windows, hidden, mixture,
               epochs, init_state, yaw_limit, pitch_limit, total_samples, minutes, args):
    import torch

    torch.manual_seed(seed)
    np.random.seed(seed)
    model = AimGRU(FEATURE_COUNT, hidden, mixture)
    if init_state is not None:
        model.load_state_dict(init_state)
    optimizer = torch.optim.Adam(model.parameters(), lr=LR)
    generator = np.random.default_rng(seed)
    best_state = {key: value.detach().clone() for key, value in model.state_dict().items()}
    best_loss = float("inf")
    patience = 0

    for epoch in range(1, epochs + 1):
        model.train()
        for batch in make_batches(train_windows, args.batch, generator):
            features, targets, mask, _ = pack_batch(batch)
            optimizer.zero_grad()
            moving, logits, means, logsig, _ = model(features)
            loss = mixture_nll(moving, logits, means, logsig, targets, mask)
            if not torch.isfinite(loss):
                fail("потеря стала NaN на эпохе {}".format(epoch))
            loss.backward()
            torch.nn.utils.clip_grad_norm_(model.parameters(), 5.0)
            optimizer.step()

        validation = evaluate(model, val_windows, args.batch)
        if math.isfinite(validation) and validation < best_loss:
            best_loss = validation
            best_state = {key: value.detach().clone() for key, value in model.state_dict().items()}
            patience = 0
        else:
            patience += 1

        fraction = ((seed - 1) + epoch / epochs) / max(1, args.seeds)
        percent = min(99, int(round(fraction * 100.0)))
        print("прогресс {}% эпоха {} val {:.4f} лучший {:.4f}".format(
            percent, epoch, validation, best_loss), flush=True)

        if patience >= args.patience:
            break

    model.load_state_dict(best_state)
    model.eval()
    validation = evaluate(model, val_windows, args.batch)
    if not math.isfinite(validation):
        validation = best_loss

    payload = export_payload(model, args.mean, args.std, yaw_limit, pitch_limit, {
        "validationLoss": round(float(validation), 6),
        "samples": int(total_samples),
        "minutes": round(float(minutes), 3),
        "seed": int(seed),
        "epochs": int(epoch),
    })
    return payload, validation


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--data", required=True)
    parser.add_argument("--out", default="model.json")
    parser.add_argument("--datasets")
    parser.add_argument("--epochs", type=int, default=25)
    parser.add_argument("--seeds", type=int, default=1)
    parser.add_argument("--init")
    parser.add_argument("--hidden", type=int, default=DEFAULT_HIDDEN)
    parser.add_argument("--mix", type=int, default=DEFAULT_MIX)
    parser.add_argument("--patience", type=int, default=6)
    parser.add_argument("--batch", type=int, default=0)
    args = parser.parse_args()
    args.epochs = max(1, args.epochs)
    args.seeds = max(1, args.seeds)
    args.hidden = max(8, args.hidden)
    args.mix = max(1, args.mix)

    try:
        import torch
    except Exception:
        fail("нет pytorch: pip install torch")

    torch.set_num_threads(max(1, os.cpu_count() or 1))

    rows = load_rows(args.data, args.datasets)
    feature_matrix = np.asarray([row[5] for row in rows], dtype=np.float32)
    mean = feature_matrix.mean(axis=0)
    std = feature_matrix.std(axis=0)
    std[std < 1e-3] = 1.0
    args.mean = mean
    args.std = std

    sessions = group_sessions(rows)
    names = sorted(sessions)
    validation_sessions = set()
    if len(names) >= 2:
        count = max(1, int(round(len(names) * 0.2)))
        validation_sessions = set(names[-count:])

    train_rows = [row for name in names if name not in validation_sessions for row in sessions[name]]
    val_rows = [row for name in names if name in validation_sessions for row in sessions[name]]
    train_runs = build_runs(train_rows)
    val_runs = build_runs(val_rows)

    if not train_runs:
        fail("не набрать обучающих последовательностей из данных")

    all_windows = make_windows(train_runs)
    if not all_windows:
        fail("слишком короткие последовательности")

    if not val_runs:
        rng = np.random.default_rng(1234)
        rng.shuffle(all_windows)
        cut = max(1, int(len(all_windows) * 0.1))
        val_windows = all_windows[:cut]
        train_windows = all_windows[cut:] or all_windows
    else:
        val_windows = make_windows(val_runs)
        train_windows = all_windows

    if len(val_windows) < MIN_VAL_RUNS:
        val_windows = val_windows or train_windows

    train_windows = normalize_windows(train_windows, mean, std)
    val_windows = normalize_windows(val_windows, mean, std)
    args.batch = args.batch if args.batch > 0 else (128 if len(train_windows) <= 512 else BATCH)

    dyaw = np.asarray([row[3] for row in rows], dtype=np.float32)
    dpitch = np.asarray([row[4] for row in rows], dtype=np.float32)
    yaw_limit = float(np.clip(np.percentile(np.abs(dyaw), 99.5), 8.0, 45.0))
    pitch_limit = float(np.clip(np.percentile(np.abs(dpitch), 99.5), 4.0, 30.0))

    init_state = None
    if args.init:
        try:
            with open(args.init, "r", encoding="utf-8") as handle:
                payload = json.load(handle)
            init_state = state_from_payload(payload, args.hidden, args.mix)
        except Exception:
            init_state = None

    samples = len(rows)
    minutes = samples / ROWS_PER_MINUTE
    print("данных: {} строк, {} окон, {} сессий".format(samples, len(train_windows), len(names)),
        flush=True)

    best_payload = None
    best_loss = float("inf")
    started = time.time()

    for seed in range(1, args.seeds + 1):
        payload, validation = train_seed(
            seed, train_windows, val_windows, args.hidden, args.mix,
            args.epochs, init_state, yaw_limit, pitch_limit, samples, minutes, args)
        if math.isfinite(validation) and validation < best_loss:
            best_loss = validation
            best_payload = payload

    if best_payload is None:
        fail("не удалось обучить модель")

    best_payload["training"]["seconds"] = round(time.time() - started, 1)
    encoded = dump_payload(best_payload)

    if args.out and args.out != "-":
        with open(args.out, "w", encoding="utf-8") as handle:
            handle.write(encoded)

    print("@@model " + encoded, flush=True)
    print("готово: val {:.4f}, {:.1f} c".format(best_loss, time.time() - started), flush=True)


if __name__ == "__main__":
    main()
