package api.dao.comparison;

import api.dao.BaseDao;
import api.models.BaseModel;
import api.models.comparison.ModelComparator;
import api.models.comparison.ModelComparisonConfigLoader;
import org.assertj.core.api.AbstractAssert;

/**
 * Сравнение DTO (ответ API) с DAO (строка из БД) по правилам из dao-comparison.properties.
 * Загрузчик конфига и сам компаратор — те же, что для сравнения двух DTO, меняется только файл с правилами.
 */
public class DaoAndModelAssertions extends AbstractAssert<DaoAndModelAssertions, Object> {

    private static final String CONFIG_FILE = "dao-comparison.properties";

    private final BaseModel apiModel;
    private final BaseDao daoModel;

    private DaoAndModelAssertions(BaseModel apiModel, BaseDao daoModel) {
        super(apiModel, DaoAndModelAssertions.class);
        this.apiModel = apiModel;
        this.daoModel = daoModel;
    }

    public static DaoAndModelAssertions assertThat(BaseModel apiModel, BaseDao daoModel) {
        return new DaoAndModelAssertions(apiModel, daoModel);
    }

    public DaoAndModelAssertions match() {
        if (daoModel == null) {
            failWithMessage("В БД не найдена запись для %s", apiModel.getClass().getSimpleName());
        }

        ModelComparisonConfigLoader configLoader = new ModelComparisonConfigLoader(CONFIG_FILE);
        ModelComparisonConfigLoader.ComparisonRule rule = configLoader.getRuleFor(apiModel.getClass());

        if (rule == null) {
            failWithMessage("Нет правила сравнения для %s в %s", apiModel.getClass().getSimpleName(), CONFIG_FILE);
        }
        if (!rule.getResponseClassSimpleName().equals(daoModel.getClass().getSimpleName())) {
            failWithMessage("Правило для %s описано для %s, а передан %s",
                    apiModel.getClass().getSimpleName(),
                    rule.getResponseClassSimpleName(),
                    daoModel.getClass().getSimpleName());
        }

        ModelComparator.ComparisonResult result =
                ModelComparator.compareFields(apiModel, daoModel, rule.getFieldMappings());

        if (!result.isSuccess()) {
            failWithMessage("DTO и DAO не совпадают:\n%s", result);
        }
        return this;
    }
}
