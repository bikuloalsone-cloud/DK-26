package com.dk26.football

/** Original DK-26 player-card offers. Ratings/prices are game-balancing values, not official rankings. */
data class MarketOffer(
    val id: String,
    val firstName: String,
    val lastName: String,
    val era: String,
    val country: String,
    val position: PlayerPosition,
    val overall: Int,
    val price: Int,
    val styles: Set<PlayStyle>,
    val preferredFoot: PreferredFoot = PreferredFoot.RIGHT
) {
    val fullName: String get() = "$firstName $lastName"

    fun toFootballPlayer(): FootballPlayer {
        fun stat(value: Int) = value.coerceIn(1, 99)
        val attacking = when (position) {
            PlayerPosition.STRIKER, PlayerPosition.LEFT_WINGER, PlayerPosition.RIGHT_WINGER -> overall + 2
            PlayerPosition.ATTACKING_MIDFIELDER -> overall
            else -> overall - 10
        }
        val defending = when (position) {
            PlayerPosition.GOALKEEPER -> overall - 15
            PlayerPosition.CENTRE_BACK, PlayerPosition.LEFT_BACK, PlayerPosition.RIGHT_BACK,
            PlayerPosition.DEFENSIVE_MIDFIELDER -> overall - 2
            else -> overall - 17
        }
        val pace = when (position) {
            PlayerPosition.CENTRE_BACK, PlayerPosition.GOALKEEPER -> overall - 10
            else -> overall + 1
        }
        val passing = when (position) {
            PlayerPosition.CENTRAL_MIDFIELDER, PlayerPosition.ATTACKING_MIDFIELDER,
            PlayerPosition.DEFENSIVE_MIDFIELDER -> overall + 1
            else -> overall - 4
        }
        val dribble = when (position) {
            PlayerPosition.LEFT_WINGER, PlayerPosition.RIGHT_WINGER,
            PlayerPosition.ATTACKING_MIDFIELDER -> overall + 2
            else -> overall - 3
        }
        val attrs = PlayerAttributes(
            acceleration = stat(pace + 2), sprintSpeed = stat(pace),
            finishing = stat(attacking), shotPower = stat(attacking + 1),
            longShots = stat(attacking - 2), positioning = stat(attacking),
            shortPassing = stat(passing), longPassing = stat(passing - 1),
            vision = stat(passing + 2), crossing = stat(passing - 1),
            dribbling = stat(dribble), ballControl = stat(dribble + 1),
            agility = stat(pace), balance = stat(dribble), reactions = stat(overall),
            stamina = stat(overall - 3), strength = stat(defending + 3),
            jumping = stat(defending - 2), aggression = stat(defending),
            interceptions = stat(defending), defensiveAwareness = stat(defending),
            standingTackle = stat(defending), slidingTackle = stat(defending - 1),
            heading = stat(if (position == PlayerPosition.STRIKER || position == PlayerPosition.CENTRE_BACK) overall else overall - 8)
        )
        val appearance = PlayerAppearance(
            skinTone = (id.hashCode().ushr(1) % 6), heightCm = if (position == PlayerPosition.CENTRE_BACK) 186 else 180,
            weightKg = 76, headShape = 1, faceWidth = 1f, jawWidth = 1f, noseSize = 1f,
            eyeShape = 1, eyeColor = 0, hairStyle = 2, hairColor = 1, facialHair = 0, bodyType = 1
        )
        return FootballPlayer(
            id = id, firstName = firstName, lastName = lastName, nationality = country,
            birthYear = 1980, club = "DK Legends", shirtNumber = (id.hashCode().ushr(1) % 99) + 1,
            position = position, alternativePositions = emptyList(), preferredFoot = preferredFoot,
            overallRating = overall, potential = overall, weakFoot = 4, skillMoves = if (PlayStyle.TECHNICAL_DRIBBLING in styles) 5 else 3,
            workRateAttack = 3, workRateDefense = 2, appearance = appearance,
            attributes = attrs, goalkeeper = if (position == PlayerPosition.GOALKEEPER) {
                GoalkeeperAttributes(overall, overall - 2, overall - 4, overall + 1, overall, overall - 8)
            } else null,
            playStyles = styles
        )
    }
}

/** Curated fictional-card market featuring real football history names; no official likenesses or club marks. */
object DK26MarketCatalog {
    private fun offer(
        id: String, first: String, last: String, era: String, country: String,
        position: PlayerPosition, rating: Int, vararg styles: PlayStyle,
        foot: PreferredFoot = PreferredFoot.RIGHT
    ) = MarketOffer(id, first, last, era, country, position, rating,
        price = 250 + (rating - 75).coerceAtLeast(0) * 55,
        styles = styles.toSet(), preferredFoot = foot)

    val offers: List<MarketOffer> = listOf(
        offer("legend_pelé", "Pelé", "", "1960–70", "Brésil", PlayerPosition.STRIKER, 98, PlayStyle.AERIAL_THREAT, PlayStyle.FINESSE_SHOT, PlayStyle.QUICK_CONTROL, foot = PreferredFoot.BOTH),
        offer("legend_eusebio", "Eusébio", "", "1960–70", "Portugal", PlayerPosition.STRIKER, 94, PlayStyle.POWER_SHOT, PlayStyle.SPEED_BURST),
        offer("legend_best", "George", "Best", "1960–70", "Irlande du Nord", PlayerPosition.RIGHT_WINGER, 93, PlayStyle.TECHNICAL_DRIBBLING, PlayStyle.SPEED_BURST),
        offer("legend_cruyff", "Johan", "Cruyff", "1970", "Pays-Bas", PlayerPosition.ATTACKING_MIDFIELDER, 96, PlayStyle.QUICK_CONTROL, PlayStyle.THROUGH_PASS, PlayStyle.TECHNICAL_DRIBBLING),
        offer("legend_beckenbauer", "Franz", "Beckenbauer", "1970", "Allemagne", PlayerPosition.CENTRE_BACK, 95, PlayStyle.INTERCEPTOR, PlayStyle.LONG_PASS),
        offer("legend_muller", "Gerd", "Müller", "1970", "Allemagne", PlayerPosition.STRIKER, 94, PlayStyle.POWER_SHOT, PlayStyle.AERIAL_THREAT),
        offer("legend_zico", "Zico", "", "1970–80", "Brésil", PlayerPosition.ATTACKING_MIDFIELDER, 94, PlayStyle.FINESSE_SHOT, PlayStyle.THROUGH_PASS),
        offer("legend_maradona", "Diego", "Maradona", "1980", "Argentine", PlayerPosition.ATTACKING_MIDFIELDER, 98, PlayStyle.TECHNICAL_DRIBBLING, PlayStyle.QUICK_CONTROL, PlayStyle.THROUGH_PASS, foot = PreferredFoot.LEFT),
        offer("legend_platini", "Michel", "Platini", "1980", "France", PlayerPosition.ATTACKING_MIDFIELDER, 95, PlayStyle.FINESSE_SHOT, PlayStyle.THROUGH_PASS),
        offer("legend_vanbasten", "Marco", "van Basten", "1980–90", "Pays-Bas", PlayerPosition.STRIKER, 95, PlayStyle.FINESSE_SHOT, PlayStyle.AERIAL_THREAT),
        offer("legend_maldini", "Paolo", "Maldini", "1980–2000", "Italie", PlayerPosition.CENTRE_BACK, 96, PlayStyle.INTERCEPTOR, PlayStyle.POWER_TACKLE, foot = PreferredFoot.LEFT),
        offer("legend_baggio", "Roberto", "Baggio", "1990", "Italie", PlayerPosition.ATTACKING_MIDFIELDER, 94, PlayStyle.FINESSE_SHOT, PlayStyle.TECHNICAL_DRIBBLING),
        offer("legend_romario", "Romário", "", "1990", "Brésil", PlayerPosition.STRIKER, 94, PlayStyle.QUICK_CONTROL, PlayStyle.FINESSE_SHOT),
        offer("legend_r9", "Ronaldo", "Nazário", "1990–2000", "Brésil", PlayerPosition.STRIKER, 97, PlayStyle.SPEED_BURST, PlayStyle.QUICK_CONTROL, PlayStyle.POWER_SHOT),
        offer("legend_zidane", "Zinédine", "Zidane", "1990–2000", "France", PlayerPosition.ATTACKING_MIDFIELDER, 96, PlayStyle.TECHNICAL_DRIBBLING, PlayStyle.LONG_PASS, PlayStyle.QUICK_CONTROL),
        offer("legend_buffon", "Gianluigi", "Buffon", "1990–2010", "Italie", PlayerPosition.GOALKEEPER, 95, PlayStyle.REFLEX_SAVES, PlayStyle.RUSH_OUT),
        offer("legend_henry", "Thierry", "Henry", "1990–2000", "France", PlayerPosition.STRIKER, 95, PlayStyle.SPEED_BURST, PlayStyle.FINESSE_SHOT),
        offer("legend_ronaldinho", "Ronaldinho", "Gaúcho", "2000", "Brésil", PlayerPosition.LEFT_WINGER, 96, PlayStyle.TECHNICAL_DRIBBLING, PlayStyle.QUICK_CONTROL, PlayStyle.FINESSE_SHOT),
        offer("legend_rivaldo", "Rivaldo", "", "1990–2000", "Brésil", PlayerPosition.ATTACKING_MIDFIELDER, 94, PlayStyle.POWER_SHOT, PlayStyle.FINESSE_SHOT, foot = PreferredFoot.LEFT),
        offer("legend_kaka", "Kaká", "", "2000", "Brésil", PlayerPosition.ATTACKING_MIDFIELDER, 93, PlayStyle.SPEED_BURST, PlayStyle.THROUGH_PASS),
        offer("legend_xavi", "Xavi", "Hernández", "2000–10", "Espagne", PlayerPosition.CENTRAL_MIDFIELDER, 95, PlayStyle.LONG_PASS, PlayStyle.THROUGH_PASS, PlayStyle.QUICK_CONTROL),
        offer("legend_iniesta", "Andrés", "Iniesta", "2000–10", "Espagne", PlayerPosition.CENTRAL_MIDFIELDER, 95, PlayStyle.TECHNICAL_DRIBBLING, PlayStyle.QUICK_CONTROL, PlayStyle.THROUGH_PASS),
        offer("legend_casillas", "Iker", "Casillas", "2000–10", "Espagne", PlayerPosition.GOALKEEPER, 93, PlayStyle.REFLEX_SAVES, PlayStyle.RUSH_OUT),
        offer("legend_cristiano", "Cristiano", "Ronaldo", "2000–20", "Portugal", PlayerPosition.LEFT_WINGER, 98, PlayStyle.SPEED_BURST, PlayStyle.POWER_SHOT, PlayStyle.AERIAL_THREAT),
        offer("legend_messi", "Lionel", "Messi", "2000–20", "Argentine", PlayerPosition.RIGHT_WINGER, 99, PlayStyle.FINESSE_SHOT, PlayStyle.TECHNICAL_DRIBBLING, PlayStyle.QUICK_CONTROL, PlayStyle.THROUGH_PASS, foot = PreferredFoot.LEFT),
        offer("legend_modric", "Luka", "Modrić", "2010–20", "Croatie", PlayerPosition.CENTRAL_MIDFIELDER, 94, PlayStyle.LONG_PASS, PlayStyle.TECHNICAL_DRIBBLING),
        offer("legend_neymar", "Neymar", "Jr", "2010–20", "Brésil", PlayerPosition.LEFT_WINGER, 95, PlayStyle.TECHNICAL_DRIBBLING, PlayStyle.QUICK_CONTROL, PlayStyle.FINESSE_SHOT),
        offer("legend_salah", "Mohamed", "Salah", "2010–20", "Égypte", PlayerPosition.RIGHT_WINGER, 94, PlayStyle.SPEED_BURST, PlayStyle.FINESSE_SHOT, foot = PreferredFoot.LEFT),
        offer("legend_mbappe", "Kylian", "Mbappé", "2010–20", "France", PlayerPosition.STRIKER, 96, PlayStyle.SPEED_BURST, PlayStyle.FINESSE_SHOT),
        offer("legend_haaland", "Erling", "Haaland", "2020", "Norvège", PlayerPosition.STRIKER, 95, PlayStyle.POWER_SHOT, PlayStyle.AERIAL_THREAT)
    )

    fun find(id: String): MarketOffer? = offers.firstOrNull { it.id == id }
}
