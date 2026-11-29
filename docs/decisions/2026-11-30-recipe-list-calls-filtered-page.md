# The recipe list calls the filtered page

## Decision

The recipe store has one list operation. It requests `recipes_filter_paginated`. Filter choices request `recipe_filters`. Detail requests `recipes/{id}`. The list does not request `diet_recommendations`. A limit is `results_per_page` on the filtered page. `time_max` is sent only when it is below 1470. A country value is the text before the last colon.

## Why

`docs/parity.md` says one store operation covers the see-all list and `recipe/GetRecipesUseCase`. Those calls use different paths. Browse and filter need the query on `recipes_filter_paginated`: `query`, `country`, `dietType`, `category`, `page`, `results_per_page`, `calories_min`, `calories_max`, `time_min`, and `time_max`. `diet_recommendations` accepts only `limit` and returns diet groups, so it cannot serve that query.

## Other ways

- `GetRecipesUseCase` in `domain/src/main/java/com/qg/caloriecounter/domain/usecase/recipe/GetRecipesUseCase.kt` calls `diet_recommendations` with `limit`.
- `GetRecipesSeeAllUseCase` in `domain/src/main/java/com/qg/caloriecounter/domain/usecase/GetRecipesUseCase.kt` calls `recipes_filter_paginated` with the filter query.

## Stood on

- `docs/tasks/028-recipes.md`. One list operation, not two copied classes.
- `docs/parity.md`. The see-all row, the limit row, and the query-parameter row.
- `data/src/main/java/com/qg/caloriecounter/data/repository/RecipeApiServiceImpl.kt`. `diet_recommendations` takes `limit`. `recipes_filter_paginated` takes the filter query, and `time_max` is sent when it is below 1470.
- `data/src/main/java/com/qg/caloriecounter/data/remote/api/recipeFilter/RecipeFiltersApiServiceImpl.kt` calls `recipe_filters`.
- `data/src/main/java/com/qg/caloriecounter/data/repository/ViewRecipeRepositoryImpl.kt` calls `recipes/{id}`.

## Supersedes

None.
