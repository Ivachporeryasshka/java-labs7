CREATE SCHEMA IF NOT EXISTS study;

CREATE TABLE IF NOT EXISTS study.music (
    id INT PRIMARY KEY,
    name VARCHAR(255) NOT NULL
);

MERGE INTO study.music KEY(id) VALUES
(1, 'Bohemian Rhapsody'),
(2, 'Stairway to Heaven'),
(3, 'Imagine'),
(4, 'Sweet Child O Mine'),
(5, 'Hey Jude'),
(6, 'Hotel California'),
(7, 'Billie Jean'),
(8, 'Wonderwall'),
(9, 'Smells Like Teen Spirit'),
(10, 'Let It Be'),
(11, 'I Want It All'),
(12, 'November Rain'),
(13, 'Losing My Religion'),
(14, 'One'),
(15, 'With or Without You'),
(16, 'Sweet Caroline'),
(17, 'Yesterday'),
(18, 'Dont Stop Believin'),
(19, 'Crazy Train'),
(20, 'Always');