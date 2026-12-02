from sync_status import desired_status


def test_closed_not_planned_is_dropped():
    assert desired_status("CLOSED", "NOT_PLANNED", set()) == "Dropped"


def test_dropped_label_wins_over_open():
    assert desired_status("OPEN", None, {"status:dropped"}) == "Dropped"


def test_closed_is_done():
    assert desired_status("CLOSED", "COMPLETED", {"status:active"}) == "Done"


def test_open_follows_label():
    assert desired_status("OPEN", None, {"status:idea", "item"}) == "Idea"
    assert desired_status("OPEN", None, {"status:active"}) == "In progress"
    assert desired_status("OPEN", None, {"status:review"}) == "In review"


def test_open_without_label_is_left_alone():
    assert desired_status("OPEN", None, {"bug"}) is None
