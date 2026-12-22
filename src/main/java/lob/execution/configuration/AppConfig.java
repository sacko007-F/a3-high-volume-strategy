
package lob.execution.configuration;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@Configuration
@ComponentScan(basePackages = "lob.execution")
@EnableAspectJAutoProxy
public class AppConfig {
}
