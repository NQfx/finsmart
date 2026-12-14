import re
from natasha import (
    Segmenter, MorphVocab, NewsEmbedding, NewsNERTagger,
    NamesExtractor, AddrExtractor, Doc,
)

segmenter = Segmenter()
morph = MorphVocab()
ner = NewsNERTagger(NewsEmbedding())
names_ext = NamesExtractor(morph)
addr_ext = AddrExtractor(morph)

_org_forms = {'ооо', 'ао', 'пао', 'зао', 'оао', 'ип', 'фгуп', 'муп', 'гбу', 'фгбу', 'нко', 'ано'}
_priority  = {'ADDR': 90, 'ORG': 80, 'PER': 70}

_token_re = re.compile(r'[a-zа-яё]+')

_add_marks = re.compile(
    r'\b(?:г|гор|город|ул|улица|д|дом|кв|квартира|пр|пр-т|просп|проспект|'
    r'пер|переулок|наб|набережная|пл|площадь|ш|шоссе|обл|область|'
    r'р-н|район|стр|корп|пос|посёлок|дер|деревня|мкр|микрорайон)\b\.?',
    re.IGNORECASE,
)

def _has_org_form(s: str) -> bool:
    return any(t in _org_forms for t in _token_re.findall(s.lower()))

def find_persons(doc, text):
    for s in doc.spans:
        if s.type != 'PER':
            continue

        if not list(names_ext(s.text)):
            continue

        yield ('PER', s.start, s.stop, s.text)

def find_orgs(doc, text):
    for s in doc.spans:
        if s.type != 'ORG':
            continue

        left = text[max(0, s.start - 40):s.start]
        
        if _has_org_form(s.text) or _has_org_form(left) \
                or '«' in s.text or '"' in s.text:
            yield ('ORG', s.start, s.stop, s.text)

def find_addrs(text):
    for m in addr_ext(text):
        start, stop = m.start, m.stop
        span = text[start:stop]
        ctx  = text[max(0, start - 40):min(len(text), stop + 10)]

        if _add_marks.search(span) or _add_marks.search(ctx):
            yield ('ADDR', start, stop, span)

def merge(spans):
    if not spans:
        return []
    spans = sorted(spans, key=lambda x: (x[1], x[2]))
    out, cluster = [], []
    for s in spans:
        if cluster and s[1] < max(c[2] for c in cluster):
            cluster.append(s) 
        else:
            if cluster:
                out.append(_collapse(cluster))
            cluster = [s]
    if cluster:
        out.append(_collapse(cluster))
    return sorted(out, key=lambda x: x[1])

def _collapse(cluster):
    start = min(s[1] for s in cluster)
    stop  = max(s[2] for s in cluster)
    best  = max(cluster, key=lambda s: (s[2] - s[1], _priority.get(s[0], 0)))
    return (best[0], start, stop, None)

def find_pii(text):
    doc = Doc(text)
    doc.segment(segmenter)
    doc.tag_ner(ner)
    spans = list(find_persons(doc, text)) \
          + list(find_orgs(doc, text)) \
          + list(find_addrs(text))
    return merge(spans)

def redact(text):
    for kind, start, stop, _ in reversed(find_pii(text)):
        text = text[:start] + f'<{kind}>' + text[stop:]
    return text
