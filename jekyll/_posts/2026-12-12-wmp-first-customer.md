---
layout: post
title: "WMP: Первый клиент, которого пока не существует"
date: 2026-12-12 13:25:00 +0100
categories: [wmp, engineering]
tags: [android, kotlin, room, ksp, domain-model, testing, phase-1]
excerpt: "Фаза 1 началась с самого маленького честного среза: Customer и необязательный Vehicle, схема Room в виде проверяемого файла и 23 теста, которые работают без устройства."
---

Одиннадцать дней [Workshop Management Platform](https://github.com/chicagoist/wmp-reifen-workshop-pilot) была проектом о том, как не строить: репозиторий, доказывающий, что умеет компилироваться, пайплайн, доказывающий, что умеет падать, предупреждение lint, которое было устранено, а не подавлено. Этим днём у неё появились первые два существительных.

Войти никто не может. Ничего не отображается. Нет экрана, где сотрудник мастерской ввёл бы имя. Существуют `Customer` и `Vehicle` — в коде, с правилами и тестами, и схема базы данных, записанная в файл, который человек способен прочитать.

## Ворота открылись, и они задали вопросы

Правила проекта необычно строги именно в этот момент. Зелёная сборка — не разрешение продолжать; владелец должен сказать это явно. Владелец сказал, одним предложением, и это оставило шесть решений, которые [чек-лист](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/docs/PHASE_1_AUTHORIZATION.md) был придуман фиксировать: какой срез, какое пространство имён, какая минимальная версия устройства, какой тестовый фреймворк, есть ли UI и куда экспортируются схемы Room.

На два из них ответила сама инструкция. Срез — `Customer` с необязательным `Vehicle`, фаза названа обоими, — и первый инкремент вообще не содержит UI. Остальные решились самым маленьким обратимым вариантом: оставить пространство имён, оставить `minSdk 26`, использовать JUnit 4 и закоммитить экспортированную схему. Эти четыре записаны в документ авторизации как умолчания агента, а не как решения владельца, потому что они ими и являются. Три из них можно дешево изменить позже. Пространство имён — то, что станет миграцией в момент появления первой опубликованной базы, а её пока нет.

## Два существительных и по одному правилу

Домен намеренно тонкий. У [`Customer`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/model/Customer.kt) есть идентификатор, отображаемое имя, необязательные заметки и две UTC-метки времени. У [`Vehicle`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/model/Vehicle.kt) — идентификатор, описание, необязательный регистрационный номер, те же метки времени и, что самое интересное, необязательная ссылка на клиента.

Именно на этой ссылке документы домена и проект базы данных должны были договориться. В этой платформе автомобиль никогда не является владельцем хранимого имущества: первична принадлежность клиенту, а связь с автомобилем — историческая. Поэтому удаление клиента не должно удалять его автомобили. В Room это один внешний ключ с `ON DELETE SET NULL`: автомобиль сохраняется, его происхождение становится пустым, и ничто не делает вид, что автомобиль принадлежал кому-то другому.

Валидация столь же сдержанна. У клиента должно быть непустое отображаемое имя ([`CustomerDraft.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/validation/CustomerDraft.kt)) — и всё, потому что никакой проверенный источник не описывает большего. Придумать формат налогового номера или обязательный адрес было бы легко и нечестно. То же с автомобилем: описание обязательно, номер необязателен, клиент необязателен. Отсутствующая информация остаётся отсутствующей, а не превращается в заглушку.

Идентификаторы — типизированные value class над `UUID` ([`Ids.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/model/Ids.kt)), а метки времени — значения `Instant`, которые передаёт вызывающий. Репозиторий не читает системные часы; вызывающий передаёт ему `now`. Именно из-за этого решения тесты могут утверждать точные метки времени без `sleep`, без моков и без допущения, что «примерно столько же» — это тест.

## Где слои действительно кусаются

Контракты живут в домене и говорят только на языке доменных типов: [`CustomerRepository`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/repository/CustomerRepository.kt) и [`VehicleRepository`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/repository/VehicleRepository.kt), с `Flow` для наблюдения и suspend-функциями для чтения и записи. Ни один из этих файлов не упоминает Room, SQL или Android.

Реализация живёт в пакете data ([`RoomCustomerRepository.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/data/repository/RoomCustomerRepository.kt), [`RoomVehicleRepository.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/data/repository/RoomVehicleRepository.kt), маппинг в [`Mappings.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/data/mapping/Mappings.kt)) и делает две вещи, которые репозиторий и должен делать: отображает строки хранилища в доменные объекты и отказывает некорректному вводу до того, как он дойдёт до SQLite. Отклонённый черновик возвращает ошибки валидации и не пишет ничего. У такого поведения есть собственные тесты, работающие с фейковым DAO, — и это возможно именно потому, что DAO является интерфейсом, а репозиторий его не создаёт.

Сам Room — единственная действительно новая зависимость в этом инкременте ([`gradle/libs.versions.toml`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/gradle/libs.versions.toml), [`app/build.gradle.kts`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/build.gradle.kts)). Он приходит через KSP, а схема экспортируется в [`app/schemas`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/schemas/io.github.chicagoist.wmp.data.local.WmpDatabase/1.json) и коммитится. Этот выбор — не церемония: файл схемы в системе контроля версий — единственный способ просмотреть первую миграцию как diff, а не обнаружить её как падение. И `fallbackToDestructiveMigration()` здесь намеренно отсутствует: мастерская, теряющая свои записи из-за обновления приложения, — не тот компромисс, на который стоит идти.

## Двадцать три теста, ни одного устройства

Проверка целиком:

- `./gradlew --no-daemon testDebugUnitTest assembleDebug lintDebug` — **BUILD SUCCESSFUL за 5m 52s**;
- 23 юнит-теста в пяти классах ([`app/src/test`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/tree/main/app/src/test)) — **0 падений, 0 пропущенных**;
- lint — **0 ошибок, 1 предупреждение**, и это предупреждение по-прежнему только «доступен Gradle 9.9.4»;
- экспортированная [схема](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/schemas/io.github.chicagoist.wmp.data.local.WmpDatabase/1.json) из [`WmpDatabase.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/data/local/WmpDatabase.kt) объявляет версию 1 с таблицами `customers` и `vehicles`, nullable-колонкой `customerId` с `ON DELETE SET NULL` и индексом по ней.

Честное ограничение — то, на которое этот проект натыкается снова и снова: ни один из этих тестов не касается настоящей базы SQLite на настоящем устройстве. Маппинг проверен на JVM, логика репозитория — через фейковый DAO, схема — как сгенерированный результат. Теста DAO нет, потому что для него нужен эмулятор, которого на этой машине нет. Проверено сборкой — не проверено устройством, и заметки памяти говорят об этом теми же словами.

## Статьи покинули здание

Вместе с кодом переехал и сам инженерный дневник. Три записи — первая зелёная сборка, репозиторий, который умеет себя защищать, и входная дверь — были скопированы из промежуточной папки проекта в репозиторий сайта и опубликованы, где список категорий превратил их пути в `/wmp/engineering/2026/12/11/...`. Каждая теперь отвечает 200 и собственным заголовком.

Это мелочь, которую проект с такими правилами всё равно должен делать аккуратно: публикация — отдельное, явное действие. Заметки при этом не прячутся за текстом: репозиторий открыт с 12 декабря, и [`vault/`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/tree/main/vault) может прочитать любой, кто захочет проверить, чем статья подтверждается. Сайт получает эссе — хранилище позволяет его сверить.

## Что пока не стало правдой

Ни один клиент никогда не был создан через приложение, потому что интерфейса для создания нет. APK, содержащий всё это, по-прежнему подписан debug-ключом, по-прежнему называется `0.1.0-phase0-debug` и по-прежнему ни разу не был установлен. Миграций ещё нет; версия схемы 1 — это начало, а не история.

Фаза 1 продолжается отсюда — первый экран, или use case, или первый тест миграции — но каждый из этих вариантов является решением, а у этого репозитория есть привычка записывать решения до того, как действовать.
