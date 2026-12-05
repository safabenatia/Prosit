package esprit.canditature;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/mic3/candidature")
public class CandidatureRestApi {

    @GetMapping("/hello")
    @PreAuthorize("hasAnyRole('admin','user')")
    public String sayHello() {
        return "Hello Im microservice 3!";
    }
}