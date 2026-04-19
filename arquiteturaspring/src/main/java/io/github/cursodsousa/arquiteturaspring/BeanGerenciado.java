package io.github.cursodsousa.arquiteturaspring;

import io.github.cursodsousa.arquiteturaspring.todos.TodoValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import org.springframework.web.context.WebApplicationContext;

@Component
//@Lazy so instancia o bean quando utilizado
//@Scope(BeanDefinition.SCOPE_SINGLETON) singleton, prototype
//@Scope(WebApplicationContext.SCOPE_REQUEST) request, session, application
public class BeanGerenciado {

    //injeta a instância de TodoValidator diretamente no atributo
    @Autowired
    private TodoValidator validator;

    //busca o bean correspondente e o passa como argumento (recomendado)
    public BeanGerenciado(TodoValidator validator) {
        this.validator = validator;
    }

    //cria o objeto e chama este metodo para setar a dependência
    @Autowired
    public void setValidator(TodoValidator validator){
        this.validator = validator;
    }
}
