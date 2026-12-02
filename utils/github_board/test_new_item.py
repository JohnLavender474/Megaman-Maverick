from new_item import next_item_id


def test_next_after_highest_lower_ticket():
    tickets = [(40, "Item 000: Bugs"), (230, "Item 190: Rush"), (300, "A bug"), (392, "Item 186: Bot")]
    assert next_item_id(tickets, 400) == "191"


def test_branch_tickets_and_higher_tickets_do_not_count():
    tickets = [(230, "Item 190: Rush"), (246, "Item 190a: Rush Jet"), (500, "Item 195: Later")]
    assert next_item_id(tickets, 400) == "191"


def test_two_parallel_placeholders_get_different_ids():
    tickets = [(230, "Item 190: Rush"), (401, "Item ???: A"), (402, "Item ???: B")]
    assert next_item_id(tickets, 401) == "191"
    assert next_item_id(tickets, 402) == "192"


def test_same_id_whether_the_lower_placeholder_is_renamed_or_not():
    before = [(230, "Item 190: Rush"), (401, "Item ???: A"), (402, "Item ???: B")]
    after = [(230, "Item 190: Rush"), (401, "Item 191: A"), (402, "Item ???: B")]
    assert next_item_id(before, 402) == next_item_id(after, 402) == "192"
