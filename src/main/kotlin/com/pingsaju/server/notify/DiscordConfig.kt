package com.pingsaju.server.notify

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.task.TaskExecutor
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import org.springframework.web.client.RestClient
import java.time.Duration

@Configuration
class DiscordConfig {
    @Bean(defaultCandidate = false)
    fun discordExecutor() =
        ThreadPoolTaskExecutor().apply {
            corePoolSize = 1
            maxPoolSize = 1
            queueCapacity = 100
            setThreadNamePrefix("discord-")
        }

    @Bean
    fun discordNotifier(
        @Value("\${pingsaju.discord-webhook-url}") webhookUrl: String,
        @Qualifier("discordExecutor") executor: TaskExecutor,
    ): DiscordNotifier {
        val requestFactory =
            SimpleClientHttpRequestFactory().apply {
                setConnectTimeout(Duration.ofSeconds(3))
                setReadTimeout(Duration.ofSeconds(5))
            }
        return DiscordNotifier(webhookUrl, RestClient.builder().requestFactory(requestFactory).build(), executor)
    }
}
