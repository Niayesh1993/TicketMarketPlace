package com.example.ticketmarketplace.di

import com.apollographql.apollo.ApolloClient
import com.example.ticketmarketplace.data.network.NetworkConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideApolloClient(): ApolloClient {
        return ApolloClient.Builder()
            .serverUrl(NetworkConfig.graphqlUrl)
            .build()
    }
}
