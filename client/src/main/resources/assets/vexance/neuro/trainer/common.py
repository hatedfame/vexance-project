"""Общие части обучения нейро-ауры.

Модель: одна GRU на тик + смесь гауссиан по (dyaw, dpitch) и бернуллиевская
голова "двигался / стоял". Функция потерь — NLL, не MSE.

Раскладка выхода (та же в Java):

    [0]                          logit вероятности движения
    [1 .. 1+K)                   logit весов компонент
    [1+K .. 1+3K)                средние: (yaw, pitch) на компоненту
    [1+3K .. 1+5K)               log sigma: (yaw, pitch) на компоненту
"""

import json
import math

import numpy as np
import torch
import torch.nn as nn

FORMAT = 2
FEATURE_NAMES = (
    "dist",
    "yawError",
    "pitchError",
    "targetYawRate",
    "targetPitchRate",
    "targetSpeed",
    "targetVerticalSpeed",
    "targetAcceleration",
    "targetVerticalAcceleration",
    "playerSpeed",
    "playerVerticalSpeed",
    "playerFallDistance",
    "attackCooldown",
    "ticksSinceAttack",
    "onGround",
    "sprinting",
    "inLiquid",
    "jumpPressed",
    "targetHealth",
    "targetHurtTime",
)
FEATURE_COUNT = len(FEATURE_NAMES)
TARGET_COLUMNS = ("t", "dyaw", "dpitch", "target", "session")
MOVE_EPS = 1e-6
LOG_SIGMA_MIN = -4.0
LOG_SIGMA_MAX = 1.5


def wrap_degrees(values):
    return (values + 180.0) % 360.0 - 180.0


class AimGRU(nn.Module):
    def __init__(self, features, hidden, mixture):
        super().__init__()
        self.hidden = hidden
        self.mixture = mixture
        self.gru = nn.GRU(features, hidden, batch_first=True)
        self.head = nn.Linear(hidden, 1 + 5 * mixture)

    def forward(self, x, state=None):
        out, state = self.gru(x, state)
        head = self.head(out)
        moving = head[..., 0]
        logits = head[..., 1:1 + self.mixture]
        mean_start = 1 + self.mixture
        sigma_start = 1 + 3 * self.mixture
        means = head[..., mean_start:sigma_start].unflatten(-1, (self.mixture, 2))
        logsig = head[..., sigma_start:].unflatten(-1, (self.mixture, 2))
        logsig = logsig.clamp(LOG_SIGMA_MIN, LOG_SIGMA_MAX)
        return moving, logits, means, logsig, state


def mixture_nll(moving_logit, logits, means, logsig, target, mask):
    """NLL смеси с отдельной вероятностью "стоял на месте"."""
    target = target.unsqueeze(-2)
    variance = torch.exp(2.0 * logsig)
    log_component = -0.5 * (
        (target - means) ** 2 / variance + 2.0 * logsig + math.log(2.0 * math.pi)
    )
    log_component = log_component.sum(-1)
    log_weights = torch.log_softmax(logits, dim=-1)
    log_mixture = torch.logsumexp(log_weights + log_component, dim=-1)

    move_probability = torch.sigmoid(moving_logit).clamp(1e-6, 1.0 - 1e-6)
    is_move = (target.abs().sum(-1) > MOVE_EPS).float()
    nll_move = -(torch.log(move_probability) + log_mixture)
    nll_still = -torch.log1p(-move_probability)
    nll = torch.where(is_move > 0.5, nll_move, nll_still)
    return (nll * mask).sum() / mask.sum().clamp(min=1.0)


def normalize(features, mean, std):
    return np.clip((features - mean) / std, -6.0, 6.0).astype(np.float32)


def state_from_payload(payload, hidden, mixture):
    if not payload:
        return None
    if payload.get("format") != FORMAT or payload.get("kind") != "gru":
        return None
    if payload.get("features") != FEATURE_COUNT:
        return None
    if payload.get("hidden") != hidden or payload.get("mix") != mixture:
        return None

    try:
        gru = payload["gru"]
        head = payload["out"]
        return {
            "gru.weight_ih_l0": torch.tensor(gru["wi"], dtype=torch.float32),
            "gru.weight_hh_l0": torch.tensor(gru["wh"], dtype=torch.float32),
            "gru.bias_ih_l0": torch.tensor(gru["bi"], dtype=torch.float32),
            "gru.bias_hh_l0": torch.tensor(gru["bh"], dtype=torch.float32),
            "head.weight": torch.tensor(head["w"], dtype=torch.float32),
            "head.bias": torch.tensor(head["b"], dtype=torch.float32),
        }
    except (KeyError, TypeError, ValueError):
        return None


def _rounded(value):
    return round(float(value), 6)


def _matrix(values):
    return [[_rounded(item) for item in row] for row in values]


def export_payload(model, mean, std, yaw_limit, pitch_limit, training):
    state = {key: value.detach().cpu().numpy() for key, value in model.state_dict().items()}
    return {
        "format": FORMAT,
        "kind": "gru",
        "units": "deg",
        "features": FEATURE_COUNT,
        "hidden": model.hidden,
        "mix": model.mixture,
        "limits": [_rounded(yaw_limit), _rounded(pitch_limit)],
        "featureMean": [_rounded(value) for value in mean],
        "featureStd": [_rounded(value) for value in std],
        "gru": {
            "wi": _matrix(state["gru.weight_ih_l0"]),
            "wh": _matrix(state["gru.weight_hh_l0"]),
            "bi": [_rounded(value) for value in state["gru.bias_ih_l0"]],
            "bh": [_rounded(value) for value in state["gru.bias_hh_l0"]],
        },
        "out": {
            "w": _matrix(state["head.weight"]),
            "b": [_rounded(value) for value in state["head.bias"]],
        },
        "training": training,
    }


def dump_payload(payload):
    return json.dumps(payload, ensure_ascii=False, separators=(",", ":"))
