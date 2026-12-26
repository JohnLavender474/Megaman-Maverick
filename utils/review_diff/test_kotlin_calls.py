import pytest

from kotlin_calls import declared_names, find_calls


def found(source):
    return [(call.callee, call.line) for call in find_calls(source)]


@pytest.mark.parametrize("source", [
    "spawn(null, false)",
    "spawn(target = null, charged = false)",
    "spawn(target = null, false)",
    "spawn(\n    null,\n    false\n)",
    "spawn(\n    target = null,\n    false\n)",
    "spawn(\n    target = null, charged = false\n)",
    "spawn(target = null,\n    charged = false\n)",
    "spawn(a == b, c)",
    "owner.spawn<Met>(a, b)",
    "fun shot() = spawn(a, b)",
    "if (spawn(a, b)) return",
])
def test_finds_a_call_that_breaks_the_rule(source):
    assert found(source) == [("spawn", 1)]


@pytest.mark.parametrize("source", [
    "spawn()",
    "spawn(null)",
    "spawn(target = null)",
    "spawn(\n    target = null,\n    charged = false\n)",
    "spawn(\n    target = null,\n    charged = false,\n)",
    "spawn(target) { a, b -> a + b }",
    "spawn({ a, b -> a + b })",
    "spawn(objectMapOf<String, Int>())",
    "private fun spawn(target: Met?, charged: Boolean) {}",
    "fun <T : Any> Met.spawn(key: Key<T>, value: T) {}",
    "class Spawn(val a: Int, val b: Int)",
    "class Spawn private constructor(val a: Int, val b: Int)",
    "// spawn(a, b)",
    "/* spawn(a, b) */",
    '"spawn(a, b) ${"x"} (c, d)"',
    "for ((a, b) in pairs) {}",
    "val (a, b) = pair",
    "Vector2(1f, 2f)",
    "gdxArrayOf(a, b)",
])
def test_passes_what_the_rule_allows(source):
    assert found(source) == []


def test_finds_the_inner_call_of_a_correct_call():
    source = "outer(\n    first = inner(a, b),\n    second = c\n)"
    assert found(source) == [("inner", 2)]


def test_a_string_and_a_comment_do_not_hide_the_next_call():
    source = 'log("(")\nval c = \'(\' // it\'s (\nval s = """a " ( """\nspawn(a, b)'
    assert found(source) == [("spawn", 4)]


def test_gives_the_line_of_each_argument():
    call, = find_calls("spawn(\n    a,\n    { b ->\n        c\n    }\n)")
    assert call.lines == (1, 2, 3)


def test_names_the_declarations_with_two_or_more_parameters():
    source = """
        fun one(a: Int) {}
        fun two(a: Int, b: Map<String, Int> = f()) {}
        fun <T> Met.typed(a: T, b: T) = a
        fun many(a: Int, vararg b: Int) {}
        class Primary(val a: Int, val b: Int)
        class Secondary : Base {
            constructor(a: Int, b: Int) : this()
        }
        class Both() : Base {
            constructor(a: Int, b: Int) : this()
        }
    """
    assert declared_names(source) == ({"two", "typed", "Primary", "Secondary", "Both"}, {"many"})
