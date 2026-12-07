package com.ada.aulas.aula06;

import com.ada.aulas.aula02.NotificacaoService;
import com.ada.aulas.aula02.Pedido;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Implementação padrão de {@link NotificacaoService} registrada no contexto do Spring Boot.
 */
@Service
public class ConsoleNotificacaoService implements NotificacaoService {

    private static final Logger log = LoggerFactory.getLogger(ConsoleNotificacaoService.class);

    @Override
    public void enviarConfirmacaoPedido(String emailCliente, Pedido pedido) {
        log.info("Notificação de confirmação enviada para {} referente ao pedido #{}", emailCliente, pedido.getId());
    }

    @Override
    public void enviarCancelamentoPedido(String emailCliente, Pedido pedido) {
        log.info("Notificação de cancelamento enviada para {} referente ao pedido #{}", emailCliente, pedido.getId());
    }
}
