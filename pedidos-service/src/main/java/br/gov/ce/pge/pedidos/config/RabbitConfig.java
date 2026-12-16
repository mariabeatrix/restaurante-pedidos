package br.gov.ce.pge.pedidos.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

   
    @Bean
    public Queue filaPedidos(@Value("${app.fila.pedidos}") String nome) {
        return new Queue(nome, true);
    }

    /** Mensagens em JSON. */
    @Bean
    public MessageConverter conversorJson() {
        Jackson2JsonMessageConverter conversor = new Jackson2JsonMessageConverter();
        DefaultJackson2JavaTypeMapper mapeador = new DefaultJackson2JavaTypeMapper();
        mapeador.setTrustedPackages("br.gov.ce.pge.*");
        conversor.setJavaTypeMapper(mapeador);
        return conversor;
    }
}