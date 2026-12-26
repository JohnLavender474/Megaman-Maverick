"""Finds the Kotlin calls that break "named arguments, one per line" (docs/CODE_STYLE.md, "Calls").

A text scan, not a compiler: it does not know which declaration a call resolves to. So it splits its hits by the name
of the callee: declared in this repo's Kotlin with two or more parameters, or not (Java, LibGDX, the Kotlin library).
"""
import re
from bisect import bisect_right
from dataclasses import dataclass

NOT_CALLS = {
    "if", "for", "while", "when", "catch", "return", "fun", "constructor", "in", "is", "as", "throw", "else", "val", "var"
}
# Java constructors and vararg functions of the libraries: their arguments cannot take names.
NEVER_NAMED = re.compile(r"Vector[23]|Color|\w*([aA]rray|[lL]ist|[sS]et|[mM]ap)Of")
CALLEE = re.compile(r"(\w+)\s*(<[\w\s.,<>?*]*>)?\($")
DECLARATION = re.compile(r"\b(fun|class|interface)\b\s*(<[^()]*?>\s*)?[\w.<>?*,\s]*$")
NAMED = re.compile(r"\w+\s*=(?!=)")
PLAIN = re.compile(r"[^/\"']+")
TYPE_ARGUMENTS = re.compile(r"\w<[\w\s.,<>?*]*>(?=[\s(,)?]|$)")


PARAMETER_LIST = re.compile(
    r"\bfun\b[^(){}=]*?(?P<function>\w+)\s*\("
    r"|\bclass\s+(?P<primary>\w+)\s*(<[^(){}]*>)?\s*((private|internal|protected)\s+)?(constructor\s*)?\("
    r"|\bclass\s+(?P<type>\w+)"
    r"|\bconstructor\s*\("
)


@dataclass(frozen=True)
class Call:
    callee: str
    line: int
    lines: tuple  # the line of the callee and of the start of each argument


def _blank(text):
    return re.sub(r"[^\n]", " ", text)


def _string_end(source, start):
    """The index after the string at start. A template can hold strings of its own."""
    quote = '"""' if source.startswith('"""', start) else '"'
    i = start + len(quote)
    while i < len(source):
        if source.startswith(quote, i):
            i += len(quote)
            while quote == '"""' and source.startswith('"', i):
                i += 1
            return i
        if quote == '"' and source[i] == "\\":
            i += 2
        elif source.startswith("${", i):
            depth, i = 1, i + 2
            while i < len(source) and depth:
                if source[i] == '"':
                    i = _string_end(source, i)
                    continue
                depth += {"{": 1, "}": -1}.get(source[i], 0)
                i += 1
        else:
            i += 1
    return i


def mask(source):
    """The source with each comment blank and each string as underscores, at the same offsets.

    So a call inside a string template is not seen.
    """
    out, i = [], 0
    while i < len(source):
        plain = PLAIN.match(source, i)
        if plain:
            out.append(plain.group())
            i = plain.end()
            continue
        if source.startswith("//", i):
            end = source.find("\n", i)
            end = len(source) if end < 0 else end
            out.append(_blank(source[i:end]))
        elif source.startswith("/*", i):
            end = source.find("*/", i + 2)
            end = len(source) if end < 0 else end + 2
            out.append(_blank(source[i:end]))
        elif source[i] == '"':
            end = min(_string_end(source, i), len(source))
            out.append(re.sub(r"[^\n]", "_", source[i:end]))
        elif char := re.match(r"'(\\u\w{4}|\\.|[^\\'\n])'", source[i:i + 9]):
            end = i + char.end()
            out.append("_" * (end - i))
        else:
            end = i + 1
            out.append(source[i])
        i = end
    return "".join(out)


def _arguments(text, start):
    """The (offset, text) of each argument of the parenthesis that opens before start, or None if it never closes."""
    depth, begin, arguments = 0, start, []
    for i in range(start, len(text)):
        char = text[i]
        if char in "([{":
            depth += 1
        elif char in ")]}" and depth:
            depth -= 1
        elif char == ")" or (char == "," and not depth):
            argument = text[begin:i]
            if argument.strip():
                arguments.append((begin + len(argument) - len(argument.lstrip()), argument.strip()))
            begin = i + 1
            if char == ")":
                return arguments
    return None


def find_calls(source):
    """The calls with two or more arguments that are not all named, or not each on a line of their own."""
    text = mask(source)
    # A comma between type arguments does not split the arguments of a call.
    text = TYPE_ARGUMENTS.sub(lambda m: m.group().replace(",", "_"), text)
    starts = [0] + [m.end() for m in re.finditer("\n", text)]
    line_of = lambda offset: bisect_right(starts, offset)
    calls = []
    for paren in re.finditer(r"\(", text):
        before = text[max(0, paren.start() - 200):paren.end()]
        callee = CALLEE.search(before)
        name = callee and callee.group(1)
        if not name or name in NOT_CALLS or NEVER_NAMED.fullmatch(name) or DECLARATION.search(before[:callee.end(1)]):
            continue
        arguments = _arguments(text, paren.end())
        if not arguments or len(arguments) < 2:
            continue
        line = line_of(paren.start())
        lines = [line] + [line_of(offset) for offset, _ in arguments]
        all_named = all(NAMED.match(argument) for _, argument in arguments)
        if not all_named or len(set(lines)) < len(lines):
            calls.append(Call(name, line, tuple(lines)))
    return calls


def declared_names(source):
    """The functions and classes that take two or more parameters, and those that take a vararg, as two sets."""
    text = TYPE_ARGUMENTS.sub(lambda m: m.group().replace(",", "_"), mask(source))
    names, varargs = set(), set()
    owner = None
    for match in PARAMETER_LIST.finditer(text):
        owner = match.group("type") or match.group("primary") or owner
        if match.group("type"):
            continue
        name = match.group("function") or owner
        parameters = _arguments(text, match.end()) or []
        if any(re.search(r"\bvararg\b", parameter) for _, parameter in parameters):
            varargs.add(name)
        elif len(parameters) >= 2:
            names.add(name)
    return names, varargs
