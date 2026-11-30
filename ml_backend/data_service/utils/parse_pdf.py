import re
import io
from decimal import Decimal
from unicodedata import category
import pymupdf
from contracts.transaction import TransactionCategory
from models.user_data import TransactionType
from schemas.parsing import ParsedTransactionOut, ParserType
from datetime import datetime

def parse_transactions_from_pdf(stram: io.BytesIO, parser_type: ParserType):
    raw_text = extract_text_from_pdf(stram)
    if parser_type == ParserType.SBER:
        return parse_sber(raw_text)

def extract_text_from_pdf(stream: io.BytesIO) -> str:
    doc = pymupdf.open(stream=stream, filetype="pdf")
    try:
        return "".join(page.get_text() for page in doc)
    finally:
        doc.close()

def parse_sber(text: str) -> list[ParsedTransactionOut]:
    
    PATTERNS = {
        'transaction': 
        re.compile(r'\d{1,2}\.\d{2}\.\d{4}\n\d{1,2}:\d{2}\n'
        r'.+\n\+?\b\d{1,3}(?:[ \u00A0\u202F]\d{3})*,\d{2}\b\n'
        r'\b\d{1,3}(?:[ \u00A0\u202F]\d{3})*,\d{2}\b\n'
        r'\d{1,2}\.\d{2}\.\d{4}\n\d+\n.+\n')
    } 

    tr = re.findall(PATTERNS['transaction'], text)
    transactions = []
    for t in tr:
        blocks = t.split('\n')
        try:
            category = translate_sber_category(blocks[2])
            if category == TransactionCategory.TRANSFERS:
                type = TransactionType.TRANSFER
            else:
                type = TransactionType.INCOME if blocks[3].startswith('+') else TransactionType.EXPENSE
            curr_transaction = ParsedTransactionOut(
            ts = datetime.strptime(f"{blocks[0]} {blocks[1]}", "%d.%m.%Y %H:%M"),
            category = category,
            amount = Decimal(blocks[3].replace('\xa0', '').replace(',','.')),
            balance = Decimal(blocks[4].replace('\xa0', '').replace(',','.')),
            type = type,
        )
        except:
            continue

        transactions.append(curr_transaction)
    
    return transactions

_SBER_CATEGORY_MAP: dict[str, TransactionCategory] = {
    "Автомобиль": TransactionCategory.AUTO,
    "АЗС": TransactionCategory.GAS_STATION,
    "Аптеки": TransactionCategory.PHARMACY,
    "Бизнес-услуги": TransactionCategory.BUSINESS_SERVICES,
    "Благотворительность": TransactionCategory.CHARITY,
    "Бытовые услуги": TransactionCategory.HOUSEHOLD_SERVICES,
    "Госплатежи и налоги": TransactionCategory.GOVERNMENT_PAYMENTS,
    "Еда с доставкой": TransactionCategory.FOOD_DELIVERY,
    "ЖКХ, связь, интернет": TransactionCategory.UTILITIES,
    "Искусство": TransactionCategory.ART,
    "Кафе, рестораны, фастфуд": TransactionCategory.RESTAURANTS_CAFES,
    "Кино и театр": TransactionCategory.CINEMA_THEATRE,
    "Комиссия": TransactionCategory.COMMISSION,
    "Кредиты": TransactionCategory.LOANS,
    "Лотереи, казино, и азартные игры": TransactionCategory.GAMBLING,
    "Маркетплейсы": TransactionCategory.MARKETPLACES,
    "Медицинские услуги": TransactionCategory.MEDICAL_SERVICES,
    "На инвестиции": TransactionCategory.INVESTMENT,
    "Образование": TransactionCategory.EDUCATION,
    "Одежда и обувь": TransactionCategory.CLOTHING_SHOES,
    "Оптовая торговля": TransactionCategory.WHOLESALE,
    "Парфюмерия и косметика": TransactionCategory.PERFUME_COSMETICS,
    "Переводы людям": TransactionCategory.PERSON_TRANSFERS,
    "Перевозка, доставка": TransactionCategory.TRANSPORT_DELIVERY,
    "Питомцы": TransactionCategory.PETS,
    "Подписки": TransactionCategory.SUBSCRIPTIONS,
    "Покупка и аренда жилья": TransactionCategory.HOUSING,
    "Прочее": TransactionCategory.OTHERS,
    "Путешествия": TransactionCategory.TRAVEL,
    "Салон красоты": TransactionCategory.BEAUTY_SALONS,
    "Самозанятость": TransactionCategory.SELF_EMPLOYMENT,
    "Снятие наличных": TransactionCategory.CASH_WITHDRAWAL,
    "Спорт и фитнес": TransactionCategory.SPORTS_FITNESS,
    "Супермаркеты": TransactionCategory.SUPERMARKETS,
    "Табачные магазины": TransactionCategory.TOBACCO_STORES,
    "Такси и каршеринг": TransactionCategory.TAXI_CAR_SHARING,
    "Товары для детей": TransactionCategory.KIDS_PRODUCTS,
    "Товары для дома": TransactionCategory.HOME_PRODUCTS,
    "Транспорт": TransactionCategory.VEHICLE,
    "Услуги страхования": TransactionCategory.INSURANCE,
    "Хобби и развлечения": TransactionCategory.HOBBIES,
    "Членские организации": TransactionCategory.MEMBERSHIP,
    "Электроника и бытовая техника": TransactionCategory.ELECTRONICS,
    "Ювелирные изделия": TransactionCategory.JEWELRY,
    "Перевод с карты": TransactionCategory.TRANSFERS,
    "Перевод на карту": TransactionCategory.TRANSFERS
}

def translate_sber_category(sber_category: str) -> TransactionCategory:
    return _SBER_CATEGORY_MAP.get(sber_category.strip(), TransactionCategory.OTHERS)

    