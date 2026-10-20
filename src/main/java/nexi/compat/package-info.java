/**
 * Optional mod integrations belong behind presence checks so an absent integration cannot break core loading.
 * Each integration will get its own package when implemented, rather than creating hard sibling dependencies.
 */
package nexi.compat;
