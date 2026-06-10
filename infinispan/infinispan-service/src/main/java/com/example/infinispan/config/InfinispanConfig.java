package com.example.infinispan.config;

import org.infinispan.configuration.cache.CacheMode;
import org.infinispan.configuration.cache.ConfigurationBuilder;
import org.infinispan.configuration.global.GlobalConfigurationBuilder;
import org.infinispan.manager.DefaultCacheManager;
import org.infinispan.manager.EmbeddedCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InfinispanConfig {

    @Bean(destroyMethod = "close")
    public EmbeddedCacheManager embeddedCacheManager() {
        GlobalConfigurationBuilder global = GlobalConfigurationBuilder.defaultClusteredBuilder()
                .cacheManagerName("infinispan-service");

        /*
         * For OpenShift, replace default JGroups stack with KUBE_PING:
         *
         * JGroupsStack stack = new JGroupsStack(
         *     "kubernetes",
         *     "KUBE_PING(namespace=your-ns,labels=app=infinispan-service)"
         * );
         * global.transport().stack(stack);
         *
         * Add dependency: org.jgroups:jgroups-kubernetes
         */

        ConfigurationBuilder builder = new ConfigurationBuilder();
        builder.clustering().cacheMode(CacheMode.DIST_SYNC);
        builder.clustering().hash().numOwners(2);
        builder.memory().maxCount(10000);
        builder.encoding().mediaType("application/x-java-object");

        DefaultCacheManager manager = new DefaultCacheManager(global.build(), builder.build());
        manager.administration().getOrCreateCache("companies", builder.build());
        return manager;
    }
}
