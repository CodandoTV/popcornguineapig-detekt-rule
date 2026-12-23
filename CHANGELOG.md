# Changelog

## [1.1.0] - 2026-12-23

- Pass detekt's rule-set `Config` from `PopcornRuleSetProvider` to `ArchitectureRulesRule` and default `active` to `true`. `ArchitectureRulesRule` now runs by default when `popcorn_guineapig_rules.config` is set and honors `active`, `excludes`, and `includes` in `detekt.yml`.

## [1.0.1] - 2026-08-03

- Improve error output when an architecture rule is violated.
