# NetHelt - AI Model - research

The data and scripts that chose and tuned the model in `src/ai_model`. How the model itself works and how to run it is described in the [module README](../README.md).

## The question

The model has to work in **any** network, without training it separately for every customer. Networks are very different: in one a ping of 3 ms is normal, in another 100 ms is normal too. The research checks which approach finds problems best in a network the model has never seen, and how to set the thresholds so that there are few false alarms.

## Data

```
research/
├── input/
│   ├── real_data/    measurements from a real network (xlsx), in the repository
│   └── generated/    data created by the scripts (csv), not in the repository
├── output/           study results (csv), not in the repository
└── profiles.yaml     the test networks and the problems added to them
```

### Real measurements

A ping every 6 seconds for about 10 hours (the night of 29-30 December 2025), 7 devices:

| File | Sheet | Device | Type |
|---|---|---|---|
| `infrastructure.xlsx` | Switch, Macierz, Router, AP | switch, disk array, router, access point | `NETWORK_DEVICE` |
| `lan_client.xlsx` | serwer, iot | server, IoT device (only about 3 h) | `LAN_CLIENT` |
| `client_wifi.xlsx` | Arkusz1 | laptop | `WIFI_CLIENT` |

There are no failures and almost no lost packets in this data, so problems are added to it on purpose.

### Test networks

The real measurements are turned into the networks described in `profiles.yaml`. Each has a different typical ping, a different jitter and a different normal packet loss:

| Network | Typical ping | Jitter | Normal loss |
|---|---|---|---|
| `LAN_STABLE` | 2-5 ms | 1-2 ms | 1 packet per day |
| `LAN_BUSY` | 5-10 ms | 2-4 ms | 1 per 5 minutes |
| `WIFI_STABLE` | 10-20 ms | 3-7 ms | 1 per hour |
| `WIFI_UNSTABLE` | 20-40 ms | 8-15 ms | 1 per 5 minutes |
| `INTERNET_GOOD` | 15-30 ms | 3-8 ms | 1 per day |
| `INTERNET_AVERAGE` | 40-70 ms | 8-15 ms | 1 per hour |
| `INTERNET_SLOW` | 70-120 ms | 15-30 ms | 1 per 5 minutes |
| `MOBILE` | 30-90 ms | 10-35 ms | 1 per 10 minutes |

All devices of one network are moved in the same way, so the differences between device types stay as in the real network: the WiFi laptop is always slower and jumpier than the switch.

### Added problems

Problems are added to part of the measurements (every second hour). Their size depends on the device: the extra delay is 2-4 times its typical ping, so in a fast network a problem is a few milliseconds, in a slow one a few hundred.

| Kind (`problem_kind`) | What happens |
|---|---|
| `latency` | the ping grows slowly for 10-30 minutes |
| `loss` | more and more packets are lost (up to 10-40%) |
| `mixed` | ping and packet loss grow together |
| `sudden_latency` | the ping jumps up for 5-15 minutes |
| `sudden_loss` | 15-30% of packets are suddenly lost |
| `outage` | the device stops answering for 1-5 minutes |

Half of the slowly growing problems end with a failure (50-100% of packets lost for 3-10 minutes). A slowdown of the whole network at once (all devices together) is checked separately.

The other hours, without added problems, are used for training and for computing the norms of the devices.

## How the results are measured

Every approach is checked on a network it has never seen:

1. Take one network as the test network.
2. Train the model and tune the thresholds on all the others.
3. Check the result on the test network.
4. Repeat for every network and average the results.

The added problems are drawn several times (seeds in `evaluation.py`). Some draws are used to tune the thresholds and others to check the result, so the thresholds are not fitted to the data they are judged on.

What is measured:

| Measure | Meaning |
|---|---|
| false alarms per day | how many times per day one device raised an alarm although nothing was wrong; an alarm lasting several minutes counts once |
| warned before failure | in how many problems that ended with a failure the alarm came before the failure |
| first alarm after | minutes from the start of a problem to the first alarm |
| precision | which part of the alarms was real |
| recall | which part of the minutes with a problem got an alarm; the start of a slow problem is almost invisible, so this is never close to 100% |
| F1 | one number combining precision and recall |

## Results

### Which approach

The approaches were compared, each with thresholds tuned for at most 1 false alarm per day:

| Approach | F1 | False alarms per day | Warned before failure |
|---|---|---|---|
| suggested threshold: alarm when the ping is above a value computed from the device's history | 0.56 | 0.0 | 62% |
| rule: alarm when the ping is X "usual spreads" above normal | 0.58 | 0.5 | 59% |
| **Isolation Forest on the deviation from the device's norm** | **0.65** | **0.4** | **79%** |
| the same, but one forest for all device types (thresholds still per type) | 0.65 | 0.4 | 78% |
| the same + comparison with other devices of the same type in the network | 0.62 | 1.0 | 75% |

The Isolation Forest on the deviation from the norm was chosen. Comparing with neighbouring devices did not help. There are few devices of one type in a network, and even devices of the same type differ. Also, when the whole network has a problem, the neighbours get worse together with the device.

### Features

The model gets two numbers per minute: `deviation` (how many usual spreads the ping is above the device's median) and `loss_excess` (packet loss above the device's usual loss). These are the average ping and packet loss, only measured against the device's own norm.

Other statistics of a minute are not used. The standard deviation and the maximum mostly follow short spikes that hit many devices at once and say nothing about a problem. A slowly growing ping hardly changes the spread inside one minute, so the standard deviation would not notice it. The difference to the previous minute reacts to sudden jumps, but a degradation grows slowly. The Isolation Forest picks the feature of every split at random, so a feature that is mostly noise takes splits away from the useful ones.

### One model or one per device type

Taken together, one forest for all types scores the same as one per type (table above, F1 0.65). By device type it does not:

| Type | F1 (per type / one for all) | Warned before failure | False alarms per day |
|---|---|---|---|
| network device | 0.69 / 0.69 | 87% / 88% | 0.5 / 0.4 |
| LAN client | 0.58 / 0.53 | 70% / 63% | 0.5 / 0.3 |
| WiFi client | 0.59 / 0.59 | 71% / 69% | 0.2 / 0.5 |

Network devices are the majority, so they hide the rest in the total. With one forest LAN clients are found later and less often (worse in 7 of 8 test networks), and WiFi clients get more than twice as many false alarms. The norms put all devices on one scale, but the shape of normal traffic still differs by type, and one forest learns mostly the network devices. So there is one forest per device type.

### Sensitivity levels

The thresholds of each level detect as much as possible within a false alarm budget: `LOW` about 0, `MEDIUM` up to 2.5, `HIGH` up to 5 per day on the networks used for tuning. Results on a network the model had never seen:

| Sensitivity | False alarms per day (mean / worst network) | Warned before failure | First alarm after | F1 |
|---|---|---|---|---|
| `LOW` | 0.1 / 0.2 | 78% | 4.6 min | 0.63 |
| `MEDIUM` | 1.9 / 4.4 | 86% | 3.7 min | 0.69 |
| `HIGH` | 4.6 / 10.2 | 90% | 3.3 min | 0.72 |

By device type, for `MEDIUM`:

| Type | F1 | False alarms per day | Warned before failure | First alarm after |
|---|---|---|---|---|
| network device | 0.72 | 1.8 | 90% | 3.6 min |
| LAN client | 0.65 | 2.0 | 84% | 4.7 min |
| WiFi client | 0.63 | 1.8 | 78% | 6.1 min |

A slowdown of the whole network is found in 76-84% of cases, depending on the sensitivity, on average after 11-14 minutes.

### New devices

Results by the length of the device's history. Until the history reaches a day, the sensitivity chosen by the user makes no difference:

| History | What works | False alarms per day | Warned before failure |
|---|---|---|---|
| 10 min | only the rules | 0 | 6% |
| 20 min | the model, learning settings | 0.6 | 71% |
| 1 h | the model, learning settings | 0.8 | 72% |
| 3 h | the model, learning settings | 1.3 | 68% |

## Running

From the `research` folder, after `poetry install` in `ai-model`:

| Command | What it does | Time |
|---|---|---|
| `poetry run python main.py --export` | creates `input/generated/training_windows.csv` and `labelled_windows.csv` to try the model by hand | about 1 min |
| `poetry run python main.py --check ../output/scores.csv` | compares the result of `ai_model predict` with the labels | a few seconds |
| `poetry run python main.py --compare` | compares the approaches | about 5 min |
| `poetry run python main.py --tune` | tunes the production model, checks it on unseen networks and with new devices | about 5 min |
| `poetry run python main.py --plot` | draws one added problem and the model's answer to `output/episode-example.png` (the figure in the thesis) | about 2 min |

Options can be combined, e.g. `--export --compare --tune` builds the networks once and runs everything.

Results of `--compare` go to `output/methods/`:

| File | Content |
|---|---|
| `methods.csv` | results of the approaches, one row per test network, draw and device type (`ALL` = all together) |
| `methods_settings.csv` | thresholds chosen for each approach |
| `methods_by_kind.csv` | one row per added problem: whether it got an alarm and after how many minutes |

Results of `--tune` go to `output/model/`:

| File | Content |
|---|---|
| `sensitivities.csv` | results of the production code for each sensitivity, one row per test network, draw and device type (`ALL` = all together) |
| `new_device.csv` | the same for devices with only 10, 20, 60 or 180 minutes of history |
| `alarm_settings.json` | thresholds tuned on all networks; copied by hand to `DEFAULT_ALARM_SETTINGS` in `src/ai_model/model.py` |

## Code files

Read them in this order:

| File | What it does |
|---|---|
| `real_data.py` | reads the xlsx files into one table of pings |
| `synthetic.py` | tools that change pings: split into hours, add random packet loss, add problems |
| `networks.py` | builds the test networks out of the real pings, using `synthetic.py` |
| `evaluation.py` | measures: false alarms per day, warned before failure, precision, recall... |
| `tune_model.py` | tunes and checks the production model |
| `compare_methods.py` | compares the production approach with four others |
| `plot_episode.py` | draws the example problem for the thesis |
| `main.py` | the commands above |
| `profiles.yaml` | parameters of the networks and the problems |

## Limitations

- All networks are built from the same 10 hours of measurements. The WiFi client is one device.
- On average every sensitivity stays within its false alarm budget on a new network, but the worst network gets about twice the budget with `MEDIUM` and `HIGH` (4.4 instead of 2.5 and 10.2 instead of 5). The worst networks are `WIFI_UNSTABLE`, `LAN_BUSY` and `INTERNET_SLOW`, all with a normal loss of 1 packet per 5 minutes; networks with rare loss stay at 0.4 or less with `MEDIUM`.
- Everything was checked with a ping every 6 seconds.
- The day of learning is an assumption; the data covers about 5 hours per device.
