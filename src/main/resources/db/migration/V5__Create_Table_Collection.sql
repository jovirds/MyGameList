CREATE TABLE `collections` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(60) NOT NULL,
  `description` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `uk_collections_name` UNIQUE (`name`)
);

CREATE TABLE `collection_games` (
  `collection_id` bigint NOT NULL,
  `game_id` bigint NOT NULL,
  `added_at` datetime(6) NOT NULL,
  PRIMARY KEY (`collection_id`, `game_id`),
  CONSTRAINT `fk_collection_games_collection` FOREIGN KEY (`collection_id`) REFERENCES `collections` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_collection_games_game` FOREIGN KEY (`game_id`) REFERENCES `game` (`id`) ON DELETE CASCADE
);
