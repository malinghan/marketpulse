package com.malinghan.marketpulse.config;

import akka.actor.AbstractExtensionId;
import akka.actor.ActorSystem;
import akka.actor.ExtendedActorSystem;
import akka.actor.Extension;
import akka.actor.Props;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ActorConfig {

    /**
     * Akka SpringExtension: allows Akka to create Spring-managed actors.
     */
    public static class SpringExtension implements Extension {
        private ApplicationContext applicationContext;

        public void initialize(ApplicationContext applicationContext) {
            this.applicationContext = applicationContext;
        }

        public Props props(String actorBeanName) {
            return Props.create(SpringActorProducer.class, applicationContext, actorBeanName);
        }
    }

    public static class SpringExtensionId extends AbstractExtensionId<SpringExtension> {
        public static final SpringExtensionId PROVIDER = new SpringExtensionId();

        @Override
        public SpringExtension createExtension(ExtendedActorSystem system) {
            return new SpringExtension();
        }
    }

    public static class SpringActorProducer implements akka.actor.IndirectActorProducer {
        private final ApplicationContext applicationContext;
        private final String actorBeanName;

        public SpringActorProducer(ApplicationContext applicationContext, String actorBeanName) {
            this.applicationContext = applicationContext;
            this.actorBeanName = actorBeanName;
        }

        @Override
        public akka.actor.Actor produce() {
            return (akka.actor.Actor) applicationContext.getBean(actorBeanName);
        }

        @Override
        @SuppressWarnings("unchecked")
        public Class<? extends akka.actor.Actor> actorClass() {
            return (Class<? extends akka.actor.Actor>) applicationContext.getType(actorBeanName);
        }
    }

    @Bean
    public ActorSystem actorSystem(ApplicationContext applicationContext) {
        ActorSystem system = ActorSystem.create("marketpulse");
        SpringExtensionId.PROVIDER.get(system).initialize(applicationContext);
        return system;
    }
}
