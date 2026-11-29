package io.github.lifeofaitor.kitapagon.core.documents

/** The offline guide: its topics in order and the official sources they cite (decision 0019). */
data class Guide(
    val topics: List<GuideTopic>,
    val sources: GuideSources,
) {
    init {
        require(topics.isNotEmpty()) { "The guide has no topics." }
        val unknown = topics.flatMap { it.sourceIds }.toSet() - sources.sources.map { it.id }.toSet()
        require(unknown.isEmpty()) { "The guide cites sources that fuentes.json does not list: $unknown" }
    }

    /** The sources one topic cites, in the order they first appear. */
    fun sourcesOf(topic: GuideTopic): List<GuideSource> = topic.sourceIds.map(sources::withId)

    companion object {
        /** Reads the topics, in the order they are shown, and `fuentes.json`. */
        fun of(
            topicTexts: List<String>,
            sourcesJson: String,
        ): Guide = Guide(topicTexts.map(GuideTopics::topicOf), GuideSources.of(sourcesJson))
    }
}
