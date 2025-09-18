# Load testing

## Описание

Данный проект разработан для сравнительного анализа производительности:
- Кастомного HTTP-сервера (разработанного в лабораторной работе 2)
- Двух реализаций JSON-парсеров: парсера из лабораторной работы 1 и стандартной библиотеки Jackson

Проект включает:
- Настройку HTTP-сервера с двумя типами эндпоинтов
- Реализацию тестовых сценариев
- Нагрузочное тестирование с использованием Apache JMeter
- Сравнительный анализ различных конфигураций


## Основные цели:

Сравнить производительность различных комбинаций:
1. Virtual Threads + Own parser
2. Virtual Thread + Jackson
3. Classic Threads + Own parser
4. Classic Threads + Jackson

Определить оптимальную конфигурацию для:
- I/O-операций (работа с файлами)
- CPU-операций (вычисления в памяти)

***Требования***
1. Java 21 или выше (для поддержки виртуальных потоков).
2. Установленный JMeter (версия 5.4 или выше).
3. Maven для сборки проекта.

## Настройка JMeter
1. Создайте новый тестовый план:
File > New или нажмите на кнопку "New" в левом верхнем углу.

2. Добавьте Thread Group и настройте следующие параметры
- Number of Threads (users): 20.
- Ramp-up period (seconds): 1.
- Loop Count: 1000.

3. Добавьте HTTP Request Sampler и настройте его:
Add > Sampler > HTTP Request.

- Request-1:

Name: HTTP Request.

Server Name or IP: localhost.

Port Number: 8082.

Method: POST.

Path: /req1.

Body Data: вставьте JSON

- Request-2:

Name: HTTP Request2.

Server Name or IP: localhost.

Port Number: 8082.

Method: POST.

Path: /req2.

Body Data: вставьте JSON

4. Добавьте HTTP Header Manager:

Add > Config Element > HTTP Header Manager

 Content-Type --> application/json.

5. Добавьте Listeners:

Add > Listener > View Results Tree.

Add > Listener > Summary Report.

Add > Listener > Response Time Graph (Interval = 500 -> Apply interval).

6. Запустите тест

## Результаты
Полные результаты в [Шклярова_нагрузочное_тестирование](./Шклярова_нагрузочное_тестирование.pdf)

