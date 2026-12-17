import signal

from stop_idle import idle_pids, main

STATUS = """   PID STATUS   INFO
 4105374 IDLE     8.10.1
 4105400 BUSY     8.10.1
 3918476 STOPPED  (stop command received)
 4023089 STOPPED  (other compatible daemons were started and after being idle for 0 minutes)
 4200000 IDLE     8.10.1
"""


def run(argv=(), daemons=None, dead=()):
    killed, lines = [], []

    def kill(pid, sig):
        if pid in dead:
            raise ProcessLookupError
        killed.append((pid, sig))

    main(list(argv), status=lambda: STATUS, is_daemon=lambda pid: daemons is None or pid in daemons,
         kill=kill, out=lines.append)
    return killed, lines


def test_parses_only_idle_lines():
    assert idle_pids(STATUS) == [4105374, 4200000]


def test_stops_only_idle_daemons_with_sigterm():
    killed, _ = run()
    assert killed == [(4105374, signal.SIGTERM), (4200000, signal.SIGTERM)]


def test_never_signals_a_busy_or_stopped_daemon():
    killed, _ = run()
    assert {pid for pid, _ in killed}.isdisjoint({4105400, 3918476, 4023089})


def test_skips_a_pid_that_is_no_gradle_daemon():
    killed, _ = run(daemons={4200000})
    assert killed == [(4200000, signal.SIGTERM)]


def test_dry_run_stops_nothing():
    killed, lines = run(["--dry-run"])
    assert killed == []
    assert lines == ["idle daemon 4105374", "idle daemon 4200000"]


def test_a_daemon_gone_before_the_signal_is_skipped():
    killed, lines = run(dead={4105374})
    assert killed == [(4200000, signal.SIGTERM)]
    assert lines[-1] == "1 idle daemon(s) stopped; busy daemons left running"
